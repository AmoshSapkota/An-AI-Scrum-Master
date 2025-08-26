package com.scrummaster;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main application class for AI Scrum Master.
 * 
 * This application provides:
 * - Sprint progress tracking and analytics
 * - AI-powered blocker detection from team updates
 * - Context-aware Q&A using RAG with Pinecone vector store
 * - Automated sprint reports and team insights
 */
@SpringBootApplication
public class AiScrumMasterApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiScrumMasterApplication.class, args);
    }

}