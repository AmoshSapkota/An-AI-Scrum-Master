package com.scrummaster.service.ai;

import com.scrummaster.dto.AIQueryRequest;
import com.scrummaster.dto.AIQueryResponse;
import com.scrummaster.model.DailyStandupEntry;
import com.scrummaster.model.Sprint;
import com.scrummaster.model.UserStory;
import org.springframework.ai.chat.ChatClient;
import org.springframework.ai.chat.ChatResponse;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingClient;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * RAG (Retrieval Augmented Generation) service for context-aware AI responses.
 * 
 * Provides intelligent Q&A capabilities by:
 * 1. Converting project data into vector embeddings and storing in Pinecone
 * 2. Retrieving relevant context based on user queries
 * 3. Generating accurate, context-aware responses using OpenAI
 * 4. Maintaining conversation memory for follow-up questions
 * 
 * This enables the AI Scrum Master to answer questions like:
 * - "What are the main blockers affecting our current sprint?"
 * - "How is team sentiment trending this week?"
 * - "Which stories are at risk of not completing?"
 * - "What were the outcomes from last sprint's retrospective?"
 */
@Service
public class RagService {

    private final ChatClient chatClient;
    private final EmbeddingClient embeddingClient;
    private final WebClient webClient;
    private final PineconeService pineconeService;
    
    @Value("${app.pinecone.index-name}")
    private String pineconeIndexName;
    
    // System prompt for context-aware AI assistant
    private static final String RAG_SYSTEM_PROMPT = """
        You are an expert AI Scrum Master assistant with access to comprehensive project data.
        
        Your role is to provide accurate, helpful insights about agile project management based on:
        - Current and historical sprint data
        - Team member performance and sentiment
        - User story progress and blockers
        - Daily standup entries and team communications
        - Sprint retrospective notes and outcomes
        
        Key principles:
        1. Always base your responses on the provided context data
        2. If you don't have specific information, clearly state the limitation
        3. Provide actionable insights and recommendations when possible
        4. Reference specific data points (dates, team members, stories) when relevant
        5. Consider both current sprint status and historical trends
        6. Maintain a helpful, professional tone appropriate for a Scrum Master
        
        Context Understanding:
        - CURRENT_SPRINT: Focus on active sprint data and immediate concerns
        - TEAM_PERFORMANCE: Analyze individual and collective team metrics
        - HISTORICAL_DATA: Look for patterns across multiple sprints
        - RETROSPECTIVE_INSIGHTS: Draw from past learnings and improvements
        
        Response Format:
        - Start with a direct answer to the question
        - Provide supporting evidence from the context
        - Include specific recommendations when appropriate
        - List data sources used in your analysis
        """;

    @Autowired
    public RagService(ChatClient chatClient, EmbeddingClient embeddingClient, WebClient.Builder webClientBuilder) {
        this.chatClient = chatClient;
        this.embeddingClient = embeddingClient;
        this.webClient = webClientBuilder.build();
        this.pineconeService = new PineconeService(webClient);
    }

    /**
     * Processes a natural language query and returns a context-aware response.
     * 
     * @param request Query request with question and context type
     * @return AI-generated response with source references and confidence score
     */
    public AIQueryResponse processQuery(AIQueryRequest request) {
        try {
            // Step 1: Generate embedding for the user's question
            List<Double> queryEmbedding = generateEmbedding(request.getQuestion());
            
            // Step 2: Retrieve relevant context from Pinecone
            List<ContextDocument> relevantContext = retrieveRelevantContext(
                queryEmbedding, request.getContextType(), 5);
            
            // Step 3: Build enriched prompt with retrieved context
            String contextualPrompt = buildContextualPrompt(request.getQuestion(), relevantContext);
            
            // Step 4: Generate AI response
            List<Message> messages = Arrays.asList(
                new SystemMessage(RAG_SYSTEM_PROMPT),
                new UserMessage(contextualPrompt)
            );
            
            Prompt prompt = new Prompt(messages);
            ChatResponse response = chatClient.call(prompt);
            String aiAnswer = response.getResult().getOutput().getContent();
            
            // Step 5: Build response with metadata
            return AIQueryResponse.builder()
                .answer(aiAnswer)
                .confidence(calculateConfidenceScore(relevantContext))
                .sources(extractSourceReferences(relevantContext))
                .contextDocumentsUsed(relevantContext.size())
                .processingTimeMs(System.currentTimeMillis() - request.getTimestamp())
                .build();
                
        } catch (Exception e) {
            return AIQueryResponse.builder()
                .answer("I apologize, but I'm unable to process your query at the moment. Please try rephrasing your question or contact support if the issue persists.")
                .confidence(0.1)
                .sources(Arrays.asList("Error during query processing"))
                .error("RAG_SERVICE_ERROR: " + e.getMessage())
                .build();
        }
    }

    /**
     * Indexes project data into Pinecone vector store for retrieval.
     * This should be called when new sprint data is added or updated.
     */
    public void indexProjectData(Sprint sprint, List<UserStory> stories, List<DailyStandupEntry> standupEntries) {
        try {
            List<DocumentToIndex> documents = new ArrayList<>();
            
            // Index sprint information
            String sprintContext = String.format(
                "Sprint: %s | Goal: %s | Timeline: %s to %s | Progress: %.1f%% | Status: %s",
                sprint.getName(), sprint.getGoal(), sprint.getStartDate(), 
                sprint.getEndDate(), sprint.getProgressPercentage(), sprint.getStatus());
            
            documents.add(new DocumentToIndex(
                "sprint_" + sprint.getId(),
                sprintContext,
                "SPRINT_INFO",
                sprint.getUpdatedAt()
            ));
            
            // Index user stories
            for (UserStory story : stories) {
                String storyContext = String.format(
                    "Story: %s | Description: %s | Status: %s | Points: %d | Assignee: %s | Priority: %s",
                    story.getTitle(), story.getDescription(), story.getStatus(),
                    story.getStoryPoints(), story.getAssigneeName(), story.getPriority());
                
                documents.add(new DocumentToIndex(
                    "story_" + story.getId(),
                    storyContext,
                    "USER_STORY",
                    story.getUpdatedAt()
                ));
            }
            
            // Index standup entries (last 30 days for relevance)
            standupEntries.stream()
                .filter(entry -> entry.getEntryDate().isAfter(java.time.LocalDate.now().minusDays(30)))
                .forEach(entry -> {
                    String standupContext = String.format(
                        "Date: %s | Member: %s | Yesterday: %s | Today: %s | Blockers: %s | Mood: %d/5 | Confidence: %d/5",
                        entry.getEntryDate(), entry.getTeamMemberName(),
                        entry.getYesterdayWork(), entry.getTodayPlan(), entry.getBlockers(),
                        entry.getMoodScore(), entry.getConfidenceLevel());
                    
                    documents.add(new DocumentToIndex(
                        "standup_" + entry.getId(),
                        standupContext,
                        "STANDUP_ENTRY",
                        entry.getCreatedAt()
                    ));
                });
            
            // Generate embeddings and store in Pinecone
            for (DocumentToIndex doc : documents) {
                List<Double> embedding = generateEmbedding(doc.getContent());
                pineconeService.upsertVector(doc.getId(), embedding, doc.getMetadata());
            }
            
        } catch (Exception e) {
            // Log error but don't fail the main operation
            System.err.println("Failed to index project data: " + e.getMessage());
        }
    }

    /**
     * Generates embedding vector for text content using OpenAI's embedding model.
     */
    private List<Double> generateEmbedding(String text) {
        EmbeddingRequest request = EmbeddingRequest.builder()
            .instructions(Arrays.asList(text))
            .build();
            
        EmbeddingResponse response = embeddingClient.call(request);
        return response.getResults().get(0).getOutput().stream()
            .map(Float::doubleValue)
            .collect(Collectors.toList());
    }

    /**
     * Retrieves relevant context documents from Pinecone based on query similarity.
     */
    private List<ContextDocument> retrieveRelevantContext(List<Double> queryEmbedding, String contextType, int topK) {
        // Build metadata filter based on context type
        Map<String, Object> filter = new HashMap<>();
        if (!"ALL".equals(contextType)) {
            filter.put("type", contextType);
        }
        
        // Query Pinecone for similar vectors
        List<PineconeMatch> matches = pineconeService.query(queryEmbedding, topK, filter);
        
        // Convert to ContextDocument objects
        return matches.stream()
            .map(match -> new ContextDocument(
                match.getId(),
                match.getMetadata().get("content").toString(),
                match.getMetadata().get("type").toString(),
                match.getScore()
            ))
            .collect(Collectors.toList());
    }

    /**
     * Builds a comprehensive prompt by combining the user question with retrieved context.
     */
    private String buildContextualPrompt(String question, List<ContextDocument> context) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("=== USER QUESTION ===\n");
        prompt.append(question).append("\n\n");
        
        prompt.append("=== RELEVANT PROJECT CONTEXT ===\n");
        for (int i = 0; i < context.size(); i++) {
            ContextDocument doc = context.get(i);
            prompt.append(String.format("Context %d (Relevance: %.2f):\n", i + 1, doc.getRelevanceScore()));
            prompt.append(doc.getContent()).append("\n\n");
        }
        
        prompt.append("=== INSTRUCTIONS ===\n");
        prompt.append("Based on the above context, please provide a comprehensive answer to the user's question. ");
        prompt.append("Include specific details from the context when relevant, and clearly indicate if information is not available. ");
        prompt.append("Provide actionable recommendations where appropriate.");
        
        return prompt.toString();
    }

    /**
     * Calculates confidence score based on the relevance of retrieved context.
     */
    private double calculateConfidenceScore(List<ContextDocument> context) {
        if (context.isEmpty()) return 0.1;
        
        double avgRelevance = context.stream()
            .mapToDouble(ContextDocument::getRelevanceScore)
            .average().orElse(0.0);
            
        // Convert similarity score to confidence (higher similarity = higher confidence)
        return Math.min(0.95, Math.max(0.1, avgRelevance));
    }

    /**
     * Extracts source references from context documents for transparency.
     */
    private List<String> extractSourceReferences(List<ContextDocument> context) {
        return context.stream()
            .map(doc -> String.format("%s (relevance: %.2f)", 
                formatSourceReference(doc.getType()), doc.getRelevanceScore()))
            .collect(Collectors.toList());
    }
    
    private String formatSourceReference(String documentType) {
        switch (documentType) {
            case "SPRINT_INFO": return "Current sprint data";
            case "USER_STORY": return "User story details";
            case "STANDUP_ENTRY": return "Daily standup entries";
            default: return "Project documentation";
        }
    }

    // Inner classes for data structure
    private static class DocumentToIndex {
        private final String id;
        private final String content;
        private final String type;
        private final LocalDateTime timestamp;
        
        public DocumentToIndex(String id, String content, String type, LocalDateTime timestamp) {
            this.id = id;
            this.content = content;
            this.type = type;
            this.timestamp = timestamp;
        }
        
        public String getId() { return id; }
        public String getContent() { return content; }
        public String getType() { return type; }
        public LocalDateTime getTimestamp() { return timestamp; }
        
        public Map<String, Object> getMetadata() {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("content", content);
            metadata.put("type", type);
            metadata.put("timestamp", timestamp.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            return metadata;
        }
    }
    
    private static class ContextDocument {
        private final String id;
        private final String content;
        private final String type;
        private final double relevanceScore;
        
        public ContextDocument(String id, String content, String type, double relevanceScore) {
            this.id = id;
            this.content = content;
            this.type = type;
            this.relevanceScore = relevanceScore;
        }
        
        public String getId() { return id; }
        public String getContent() { return content; }
        public String getType() { return type; }
        public double getRelevanceScore() { return relevanceScore; }
    }
}