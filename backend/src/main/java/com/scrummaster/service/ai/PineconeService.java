package com.scrummaster.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for interacting with Pinecone vector database.
 * 
 * Handles vector storage and similarity search for the RAG system.
 * Provides high-performance vector operations for:
 * - Storing project data embeddings
 * - Querying similar content based on user questions
 * - Managing vector metadata for context attribution
 */
@Service
public class PineconeService {
    
    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    
    @Value("${app.pinecone.api-key}")
    private String apiKey;
    
    @Value("${app.pinecone.environment}")
    private String environment;
    
    @Value("${app.pinecone.index-name}")
    private String indexName;
    
    public PineconeService(WebClient webClient) {
        this.webClient = webClient;
        this.objectMapper = new ObjectMapper();
    }
    
    /**
     * Upserts (insert or update) a vector into the Pinecone index.
     * 
     * @param id Unique identifier for the vector
     * @param embedding Vector embedding (1536 dimensions for OpenAI embeddings)
     * @param metadata Additional metadata to store with the vector
     */
    public void upsertVector(String id, List<Double> embedding, Map<String, Object> metadata) {
        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            ArrayNode vectors = requestBody.putArray("vectors");
            
            ObjectNode vector = vectors.addObject();
            vector.put("id", id);
            
            // Convert embedding to array
            ArrayNode values = vector.putArray("values");
            embedding.forEach(value -> values.add(value.floatValue()));
            
            // Add metadata
            ObjectNode metadataNode = vector.putObject("metadata");
            metadata.forEach((key, value) -> {
                if (value instanceof String) {
                    metadataNode.put(key, (String) value);
                } else if (value instanceof Number) {
                    metadataNode.put(key, ((Number) value).doubleValue());
                } else if (value instanceof Boolean) {
                    metadataNode.put(key, (Boolean) value);
                } else {
                    metadataNode.put(key, value.toString());
                }
            });
            
            // Send request to Pinecone
            webClient.post()
                .uri(buildPineconeUrl("/vectors/upsert"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();
                
        } catch (Exception e) {
            throw new RuntimeException("Failed to upsert vector to Pinecone: " + e.getMessage(), e);
        }
    }
    
    /**
     * Queries the Pinecone index for vectors similar to the provided query vector.
     * 
     * @param queryEmbedding The query vector to find similarities for
     * @param topK Number of most similar vectors to return
     * @param filter Optional metadata filter to apply
     * @return List of matching vectors with their similarity scores
     */
    public List<PineconeMatch> query(List<Double> queryEmbedding, int topK, Map<String, Object> filter) {
        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            
            // Add query vector
            ArrayNode vector = requestBody.putArray("vector");
            queryEmbedding.forEach(value -> vector.add(value.floatValue()));
            
            requestBody.put("topK", topK);
            requestBody.put("includeValues", false);
            requestBody.put("includeMetadata", true);
            
            // Add filter if provided
            if (filter != null && !filter.isEmpty()) {
                ObjectNode filterNode = requestBody.putObject("filter");
                filter.forEach((key, value) -> {
                    if (value instanceof String) {
                        filterNode.put(key, (String) value);
                    } else if (value instanceof Number) {
                        filterNode.put(key, ((Number) value).doubleValue());
                    } else if (value instanceof Boolean) {
                        filterNode.put(key, (Boolean) value);
                    }
                });
            }
            
            // Send query to Pinecone
            String response = webClient.post()
                .uri(buildPineconeUrl("/query"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();
            
            return parseQueryResponse(response);
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to query Pinecone: " + e.getMessage(), e);
        }
    }
    
    /**
     * Deletes vectors from the Pinecone index by their IDs.
     * 
     * @param ids List of vector IDs to delete
     */
    public void deleteVectors(List<String> ids) {
        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            ArrayNode idsArray = requestBody.putArray("ids");
            ids.forEach(idsArray::add);
            
            webClient.post()
                .uri(buildPineconeUrl("/vectors/delete"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();
                
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete vectors from Pinecone: " + e.getMessage(), e);
        }
    }
    
    /**
     * Gets statistics about the Pinecone index.
     * 
     * @return Index statistics including vector count and dimension
     */
    public Map<String, Object> getIndexStats() {
        try {
            String response = webClient.post()
                .uri(buildPineconeUrl("/describe_index_stats"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .retrieve()
                .bodyToMono(String.class)
                .block();
            
            JsonNode jsonResponse = objectMapper.readTree(response);
            Map<String, Object> stats = new HashMap<>();
            
            if (jsonResponse.has("totalVectorCount")) {
                stats.put("totalVectorCount", jsonResponse.get("totalVectorCount").asLong());
            }
            if (jsonResponse.has("dimension")) {
                stats.put("dimension", jsonResponse.get("dimension").asInt());
            }
            if (jsonResponse.has("indexFullness")) {
                stats.put("indexFullness", jsonResponse.get("indexFullness").asDouble());
            }
            
            return stats;
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to get index stats from Pinecone: " + e.getMessage(), e);
        }
    }
    
    /**
     * Batch upsert multiple vectors at once for better performance.
     * 
     * @param vectors List of vectors to upsert
     */
    public void batchUpsertVectors(List<VectorUpsert> vectors) {
        try {
            // Split into batches of 100 vectors (Pinecone limit)
            int batchSize = 100;
            for (int i = 0; i < vectors.size(); i += batchSize) {
                int endIndex = Math.min(i + batchSize, vectors.size());
                List<VectorUpsert> batch = vectors.subList(i, endIndex);
                
                ObjectNode requestBody = objectMapper.createObjectNode();
                ArrayNode vectorsArray = requestBody.putArray("vectors");
                
                for (VectorUpsert vectorUpsert : batch) {
                    ObjectNode vector = vectorsArray.addObject();
                    vector.put("id", vectorUpsert.getId());
                    
                    ArrayNode values = vector.putArray("values");
                    vectorUpsert.getEmbedding().forEach(value -> values.add(value.floatValue()));
                    
                    if (vectorUpsert.getMetadata() != null && !vectorUpsert.getMetadata().isEmpty()) {
                        ObjectNode metadataNode = vector.putObject("metadata");
                        vectorUpsert.getMetadata().forEach((key, value) -> {
                            if (value instanceof String) {
                                metadataNode.put(key, (String) value);
                            } else if (value instanceof Number) {
                                metadataNode.put(key, ((Number) value).doubleValue());
                            } else if (value instanceof Boolean) {
                                metadataNode.put(key, (Boolean) value);
                            } else {
                                metadataNode.put(key, value.toString());
                            }
                        });
                    }
                }
                
                webClient.post()
                    .uri(buildPineconeUrl("/vectors/upsert"))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            }
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to batch upsert vectors to Pinecone: " + e.getMessage(), e);
        }
    }
    
    /**
     * Builds the complete Pinecone API URL for the given endpoint.
     */
    private String buildPineconeUrl(String endpoint) {
        return String.format("https://%s-%s.svc.%s.pinecone.io%s", 
            indexName, "default", environment, endpoint);
    }
    
    /**
     * Parses the JSON response from Pinecone query endpoint.
     */
    private List<PineconeMatch> parseQueryResponse(String response) {
        try {
            JsonNode jsonResponse = objectMapper.readTree(response);
            JsonNode matches = jsonResponse.get("matches");
            
            if (matches == null || !matches.isArray()) {
                return new ArrayList<>();
            }
            
            List<PineconeMatch> result = new ArrayList<>();
            for (JsonNode match : matches) {
                String id = match.get("id").asText();
                double score = match.get("score").asDouble();
                
                Map<String, Object> metadata = new HashMap<>();
                JsonNode metadataNode = match.get("metadata");
                if (metadataNode != null) {
                    metadataNode.fields().forEachRemaining(entry -> {
                        String key = entry.getKey();
                        JsonNode value = entry.getValue();
                        
                        if (value.isTextual()) {
                            metadata.put(key, value.asText());
                        } else if (value.isNumber()) {
                            metadata.put(key, value.asDouble());
                        } else if (value.isBoolean()) {
                            metadata.put(key, value.asBoolean());
                        }
                    });
                }
                
                result.add(new PineconeMatch(id, score, metadata));
            }
            
            return result;
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Pinecone query response: " + e.getMessage(), e);
        }
    }
}

/**
 * Represents a vector to be upserted into Pinecone.
 */
class VectorUpsert {
    private final String id;
    private final List<Double> embedding;
    private final Map<String, Object> metadata;
    
    public VectorUpsert(String id, List<Double> embedding, Map<String, Object> metadata) {
        this.id = id;
        this.embedding = embedding;
        this.metadata = metadata;
    }
    
    public String getId() { return id; }
    public List<Double> getEmbedding() { return embedding; }
    public Map<String, Object> getMetadata() { return metadata; }
}

/**
 * Represents a match returned from Pinecone query.
 */
class PineconeMatch {
    private final String id;
    private final double score;
    private final Map<String, Object> metadata;
    
    public PineconeMatch(String id, double score, Map<String, Object> metadata) {
        this.id = id;
        this.score = score;
        this.metadata = metadata;
    }
    
    public String getId() { return id; }
    public double getScore() { return score; }
    public Map<String, Object> getMetadata() { return metadata; }
}