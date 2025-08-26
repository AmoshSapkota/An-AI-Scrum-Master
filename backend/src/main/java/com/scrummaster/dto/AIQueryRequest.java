package com.scrummaster.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for AI-powered queries.
 * 
 * Supports context-aware questions about sprint progress, team performance,
 * and project insights using RAG (Retrieval Augmented Generation).
 */
public class AIQueryRequest {
    
    @NotBlank(message = "Question is required")
    private String question;
    
    @NotNull(message = "Context type is required")
    private String contextType = "CURRENT_SPRINT";
    
    private Long sprintId; // Optional: specify which sprint to focus on
    private String teamMember; // Optional: focus on specific team member
    private boolean includeHistorical = false; // Include data from previous sprints
    private int maxResults = 5; // Maximum number of context documents to retrieve
    private double confidenceThreshold = 0.3; // Minimum confidence for including context
    private long timestamp = System.currentTimeMillis(); // Request timestamp for processing time calculation
    
    // Constructors
    public AIQueryRequest() {}
    
    public AIQueryRequest(String question) {
        this.question = question;
    }
    
    public AIQueryRequest(String question, String contextType) {
        this.question = question;
        this.contextType = contextType;
    }
    
    // Builder pattern for complex queries
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private AIQueryRequest request = new AIQueryRequest();
        
        public Builder question(String question) {
            request.question = question;
            return this;
        }
        
        public Builder contextType(String contextType) {
            request.contextType = contextType;
            return this;
        }
        
        public Builder sprintId(Long sprintId) {
            request.sprintId = sprintId;
            return this;
        }
        
        public Builder teamMember(String teamMember) {
            request.teamMember = teamMember;
            return this;
        }
        
        public Builder includeHistorical(boolean includeHistorical) {
            request.includeHistorical = includeHistorical;
            return this;
        }
        
        public Builder maxResults(int maxResults) {
            request.maxResults = maxResults;
            return this;
        }
        
        public Builder confidenceThreshold(double confidenceThreshold) {
            request.confidenceThreshold = confidenceThreshold;
            return this;
        }
        
        public AIQueryRequest build() {
            request.timestamp = System.currentTimeMillis();
            return request;
        }
    }
    
    // Business methods
    public boolean isSprintSpecific() {
        return sprintId != null;
    }
    
    public boolean isTeamMemberSpecific() {
        return teamMember != null && !teamMember.trim().isEmpty();
    }
    
    public boolean isHighConfidenceQuery() {
        return confidenceThreshold > 0.7;
    }
    
    // Getters and Setters
    public String getQuestion() {
        return question;
    }
    
    public void setQuestion(String question) {
        this.question = question;
    }
    
    public String getContextType() {
        return contextType;
    }
    
    public void setContextType(String contextType) {
        this.contextType = contextType;
    }
    
    public Long getSprintId() {
        return sprintId;
    }
    
    public void setSprintId(Long sprintId) {
        this.sprintId = sprintId;
    }
    
    public String getTeamMember() {
        return teamMember;
    }
    
    public void setTeamMember(String teamMember) {
        this.teamMember = teamMember;
    }
    
    public boolean isIncludeHistorical() {
        return includeHistorical;
    }
    
    public void setIncludeHistorical(boolean includeHistorical) {
        this.includeHistorical = includeHistorical;
    }
    
    public int getMaxResults() {
        return maxResults;
    }
    
    public void setMaxResults(int maxResults) {
        this.maxResults = maxResults;
    }
    
    public double getConfidenceThreshold() {
        return confidenceThreshold;
    }
    
    public void setConfidenceThreshold(double confidenceThreshold) {
        this.confidenceThreshold = confidenceThreshold;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}

/**
 * Enum defining supported context types for AI queries.
 */
enum ContextType {
    CURRENT_SPRINT("Focus on active sprint data and immediate concerns"),
    TEAM_PERFORMANCE("Analyze individual and collective team metrics"),
    HISTORICAL_DATA("Look for patterns across multiple sprints"),
    RETROSPECTIVE_INSIGHTS("Draw from past learnings and improvements"),
    ALL("Use all available context for comprehensive analysis");
    
    private final String description;
    
    ContextType(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}