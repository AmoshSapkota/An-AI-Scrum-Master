package com.scrummaster.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for AI-powered queries.
 * 
 * Contains the AI-generated answer along with metadata about
 * confidence, sources, and processing information.
 */
public class AIQueryResponse {
    
    private String answer;
    private double confidence;
    private List<String> sources;
    private LocalDateTime timestamp;
    private long processingTimeMs;
    private int contextDocumentsUsed;
    private String error; // Set if there was an error processing the query
    private String model = "gpt-4-turbo-preview"; // AI model used for the response
    private String responseType = "CONTEXTUAL"; // CONTEXTUAL, FALLBACK, ERROR
    
    // Default constructor
    public AIQueryResponse() {
        this.timestamp = LocalDateTime.now();
    }
    
    // Builder pattern for easy construction
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private AIQueryResponse response = new AIQueryResponse();
        
        public Builder answer(String answer) {
            response.answer = answer;
            return this;
        }
        
        public Builder confidence(double confidence) {
            response.confidence = confidence;
            return this;
        }
        
        public Builder sources(List<String> sources) {
            response.sources = sources;
            return this;
        }
        
        public Builder processingTimeMs(long processingTimeMs) {
            response.processingTimeMs = processingTimeMs;
            return this;
        }
        
        public Builder contextDocumentsUsed(int contextDocumentsUsed) {
            response.contextDocumentsUsed = contextDocumentsUsed;
            return this;
        }
        
        public Builder error(String error) {
            response.error = error;
            response.responseType = "ERROR";
            return this;
        }
        
        public Builder model(String model) {
            response.model = model;
            return this;
        }
        
        public Builder responseType(String responseType) {
            response.responseType = responseType;
            return this;
        }
        
        public AIQueryResponse build() {
            return response;
        }
    }
    
    // Business methods
    public boolean isSuccessful() {
        return error == null;
    }
    
    public boolean isHighConfidence() {
        return confidence >= 0.8;
    }
    
    public boolean isMediumConfidence() {
        return confidence >= 0.5 && confidence < 0.8;
    }
    
    public boolean isLowConfidence() {
        return confidence < 0.5;
    }
    
    public String getConfidenceLevel() {
        if (confidence >= 0.8) return "HIGH";
        if (confidence >= 0.5) return "MEDIUM";
        return "LOW";
    }
    
    public boolean hasMultipleSources() {
        return sources != null && sources.size() > 1;
    }
    
    public boolean isFastResponse() {
        return processingTimeMs < 2000; // Less than 2 seconds
    }
    
    // Getters and Setters
    public String getAnswer() {
        return answer;
    }
    
    public void setAnswer(String answer) {
        this.answer = answer;
    }
    
    public double getConfidence() {
        return confidence;
    }
    
    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }
    
    public List<String> getSources() {
        return sources;
    }
    
    public void setSources(List<String> sources) {
        this.sources = sources;
    }
    
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
    
    public long getProcessingTimeMs() {
        return processingTimeMs;
    }
    
    public void setProcessingTimeMs(long processingTimeMs) {
        this.processingTimeMs = processingTimeMs;
    }
    
    public int getContextDocumentsUsed() {
        return contextDocumentsUsed;
    }
    
    public void setContextDocumentsUsed(int contextDocumentsUsed) {
        this.contextDocumentsUsed = contextDocumentsUsed;
    }
    
    public String getError() {
        return error;
    }
    
    public void setError(String error) {
        this.error = error;
    }
    
    public String getModel() {
        return model;
    }
    
    public void setModel(String model) {
        this.model = model;
    }
    
    public String getResponseType() {
        return responseType;
    }
    
    public void setResponseType(String responseType) {
        this.responseType = responseType;
    }
}