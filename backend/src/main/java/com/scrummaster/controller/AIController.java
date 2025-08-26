package com.scrummaster.controller;

import com.scrummaster.dto.*;
import com.scrummaster.model.*;
import com.scrummaster.service.ai.BlockerDetectionService;
import com.scrummaster.service.ai.RagService;
import com.scrummaster.repository.DailyStandupEntryRepository;
import com.scrummaster.repository.SprintRepository;
import com.scrummaster.repository.UserStoryRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * REST controller for AI-powered Scrum Master features.
 * 
 * Provides endpoints for:
 * 1. AI-powered blocker detection and risk assessment
 * 2. Context-aware Q&A using RAG (Retrieval Augmented Generation)
 * 3. Sprint insights and team performance analysis
 * 4. Proactive recommendations for Scrum Masters
 * 
 * All endpoints are designed to provide actionable insights that help
 * Scrum Masters make data-driven decisions and prevent issues before
 * they impact sprint goals.
 */
@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "*") // Configure properly for production
public class AIController {

    private final BlockerDetectionService blockerDetectionService;
    private final RagService ragService;
    private final DailyStandupEntryRepository standupRepository;
    private final SprintRepository sprintRepository;
    private final UserStoryRepository storyRepository;

    @Autowired
    public AIController(
        BlockerDetectionService blockerDetectionService,
        RagService ragService,
        DailyStandupEntryRepository standupRepository,
        SprintRepository sprintRepository,
        UserStoryRepository storyRepository
    ) {
        this.blockerDetectionService = blockerDetectionService;
        this.ragService = ragService;
        this.standupRepository = standupRepository;
        this.sprintRepository = sprintRepository;
        this.storyRepository = storyRepository;
    }

    /**
     * Analyzes recent standup entries to detect potential blockers.
     * 
     * Uses AI to identify patterns, risk levels, and provide actionable recommendations.
     * 
     * @param sprintId Optional sprint ID to focus analysis (defaults to active sprint)
     * @param days Number of days to look back (defaults to 7)
     * @return Comprehensive blocker analysis with risk assessment
     */
    @PostMapping("/analyze-blockers")
    public ResponseEntity<BlockerAnalysisResult> analyzeBlockers(
            @RequestParam(required = false) Long sprintId,
            @RequestParam(defaultValue = "7") int days) {
        
        try {
            // Get the sprint to analyze
            Sprint targetSprint;
            if (sprintId != null) {
                targetSprint = sprintRepository.findById(sprintId)
                    .orElseThrow(() -> new RuntimeException("Sprint not found"));
            } else {
                // Find currently active sprint
                targetSprint = sprintRepository.findByStatus(SprintStatus.ACTIVE)
                    .stream().findFirst()
                    .orElseThrow(() -> new RuntimeException("No active sprint found"));
            }
            
            // Get recent standup entries
            LocalDate cutoffDate = LocalDate.now().minusDays(days);
            List<DailyStandupEntry> recentEntries = standupRepository
                .findBySprintIdAndEntryDateAfterOrderByEntryDateDesc(targetSprint.getId(), cutoffDate);
            
            if (recentEntries.isEmpty()) {
                return ResponseEntity.ok(BlockerAnalysisResult.builder()
                    .overallRiskLevel(RiskLevel.LOW)
                    .confidenceScore(0.1)
                    .blockers(new ArrayList<>())
                    .recommendations(Arrays.asList("No recent standup data available for analysis"))
                    .dataPointsAnalyzed(0)
                    .build());
            }
            
            // Perform AI analysis
            BlockerAnalysisResult analysis = blockerDetectionService.analyzeBlockers(recentEntries, targetSprint);
            
            // Update standup entries with AI analysis results
            updateStandupEntriesWithAIResults(recentEntries, analysis);
            
            return ResponseEntity.ok(analysis);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BlockerAnalysisResult.builder()
                    .overallRiskLevel(RiskLevel.LOW)
                    .confidenceScore(0.1)
                    .blockers(new ArrayList<>())
                    .recommendations(Arrays.asList("Error during analysis: " + e.getMessage()))
                    .dataPointsAnalyzed(0)
                    .build());
        }
    }

    /**
     * Provides context-aware answers to questions about the project.
     * 
     * Uses RAG to retrieve relevant project context and generate accurate responses.
     * 
     * Example queries:
     * - "What are the main blockers affecting our current sprint?"
     * - "How is team sentiment trending this week?"
     * - "Which stories are at risk of not completing?"
     * - "What were the key outcomes from our last retrospective?"
     */
    @PostMapping("/ask")
    public ResponseEntity<AIQueryResponse> askQuestion(@Valid @RequestBody AIQueryRequest request) {
        try {
            // Process the query using RAG
            AIQueryResponse response = ragService.processQuery(request);
            
            // Add request processing metadata
            response.setProcessingTimeMs(System.currentTimeMillis() - request.getTimestamp());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            AIQueryResponse errorResponse = AIQueryResponse.builder()
                .answer("I apologize, but I encountered an error while processing your question. Please try rephrasing or contact support if the issue persists.")
                .confidence(0.1)
                .sources(Arrays.asList("Error processing"))
                .error("QUERY_PROCESSING_ERROR: " + e.getMessage())
                .processingTimeMs(System.currentTimeMillis() - request.getTimestamp())
                .build();
                
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Generates comprehensive sprint insights using AI analysis.
     * 
     * Provides high-level overview of sprint health, team performance,
     * velocity trends, and proactive recommendations.
     */
    @GetMapping("/sprint-insights/{sprintId}")
    public ResponseEntity<SprintInsights> getSprintInsights(@PathVariable Long sprintId) {
        try {
            Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new RuntimeException("Sprint not found"));
            
            // Get comprehensive sprint data
            List<UserStory> stories = storyRepository.findBySprintId(sprintId);
            List<DailyStandupEntry> standupEntries = standupRepository
                .findBySprintIdOrderByEntryDateDesc(sprintId);
            
            // Analyze current state
            BlockerAnalysisResult blockerAnalysis = blockerDetectionService
                .analyzeBlockers(standupEntries, sprint);
            
            // Calculate team metrics
            Map<String, TeamMemberMetrics> teamMetrics = calculateTeamMetrics(standupEntries);
            
            // Generate insights
            SprintInsights insights = SprintInsights.builder()
                .sprintId(sprintId)
                .sprintName(sprint.getName())
                .overallHealth(determineSprintHealth(sprint, stories, blockerAnalysis))
                .velocityTrend(calculateVelocityTrend(sprint, stories))
                .teamSentiment(calculateTeamSentiment(standupEntries))
                .riskFactors(identifyRiskFactors(sprint, stories, blockerAnalysis))
                .recommendations(generateRecommendations(sprint, stories, blockerAnalysis, teamMetrics))
                .keyMetrics(buildKeyMetrics(sprint, stories, standupEntries))
                .blockerSummary(blockerAnalysis)
                .teamMetrics(new ArrayList<>(teamMetrics.values()))
                .generatedAt(LocalDateTime.now())
                .build();
            
            return ResponseEntity.ok(insights);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Triggers reindexing of project data in the vector store.
     * 
     * Should be called when significant project data changes occur.
     * This ensures the RAG system has access to the latest information.
     */
    @PostMapping("/reindex-data")
    public ResponseEntity<Map<String, Object>> reindexProjectData(
            @RequestParam(required = false) Long sprintId) {
        
        try {
            List<Sprint> sprintsToIndex;
            if (sprintId != null) {
                Sprint sprint = sprintRepository.findById(sprintId)
                    .orElseThrow(() -> new RuntimeException("Sprint not found"));
                sprintsToIndex = Arrays.asList(sprint);
            } else {
                // Index active sprints and recent completed sprints
                sprintsToIndex = sprintRepository.findRecentSprints(30); // Last 30 days
            }
            
            int totalDocuments = 0;
            for (Sprint sprint : sprintsToIndex) {
                List<UserStory> stories = storyRepository.findBySprintId(sprint.getId());
                List<DailyStandupEntry> standupEntries = standupRepository
                    .findBySprintIdOrderByEntryDateDesc(sprint.getId());
                
                ragService.indexProjectData(sprint, stories, standupEntries);
                totalDocuments += 1 + stories.size() + standupEntries.size(); // 1 sprint + stories + standups
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("sprintsIndexed", sprintsToIndex.size());
            result.put("totalDocuments", totalDocuments);
            result.put("timestamp", LocalDateTime.now());
            
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Gets AI system status and performance metrics.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getAISystemStatus() {
        Map<String, Object> status = new HashMap<>();
        
        try {
            // Basic system checks
            status.put("blockerDetectionService", "OPERATIONAL");
            status.put("ragService", "OPERATIONAL");
            status.put("timestamp", LocalDateTime.now());
            
            // Get some basic metrics
            long totalStandupEntries = standupRepository.count();
            long totalSprints = sprintRepository.count();
            
            status.put("totalStandupEntries", totalStandupEntries);
            status.put("totalSprints", totalSprints);
            status.put("systemHealth", "HEALTHY");
            
        } catch (Exception e) {
            status.put("systemHealth", "DEGRADED");
            status.put("error", e.getMessage());
        }
        
        return ResponseEntity.ok(status);
    }

    // Helper methods
    
    private void updateStandupEntriesWithAIResults(List<DailyStandupEntry> entries, BlockerAnalysisResult analysis) {
        // Update entries with AI analysis results
        for (DailyStandupEntry entry : entries) {
            if (entry.hasBlockers()) {
                entry.setAiBlockerDetected(true);
                entry.setAiRiskLevel(analysis.getOverallRiskLevel());
                
                // Find relevant analysis for this entry
                String aiAnalysis = analysis.getBlockers().stream()
                    .filter(blocker -> blocker.getAffectedTeamMembers() != null && 
                                     blocker.getAffectedTeamMembers().contains(entry.getTeamMemberName()))
                    .map(blocker -> blocker.getDescription() + " (Risk: " + blocker.getRiskLevel() + ")")
                    .collect(Collectors.joining("; "));
                
                if (!aiAnalysis.isEmpty()) {
                    entry.setAiAnalysis(aiAnalysis);
                }
            }
        }
        
        // Save updated entries
        standupRepository.saveAll(entries);
    }
    
    private String determineSprintHealth(Sprint sprint, List<UserStory> stories, BlockerAnalysisResult blockerAnalysis) {
        double progress = sprint.getProgressPercentage();
        int remainingDays = sprint.getRemainingDays();
        long blockedStories = stories.stream().filter(UserStory::isBlocked).count();
        
        if (blockerAnalysis.getOverallRiskLevel() == RiskLevel.CRITICAL || progress < 30 && remainingDays < 3) {
            return "AT_RISK";
        } else if (blockerAnalysis.getOverallRiskLevel() == RiskLevel.HIGH || blockedStories > 2) {
            return "MEDIUM_RISK";
        } else if (progress > 60 && blockedStories <= 1) {
            return "ON_TRACK";
        } else {
            return "NEEDS_ATTENTION";
        }
    }
    
    private String calculateVelocityTrend(Sprint sprint, List<UserStory> stories) {
        // Simplified velocity calculation - in real implementation, would compare with historical data
        double expectedProgress = (double) (LocalDate.now().toEpochDay() - sprint.getStartDate().toEpochDay()) / 
                                 (sprint.getEndDate().toEpochDay() - sprint.getStartDate().toEpochDay()) * 100;
        
        double actualProgress = sprint.getProgressPercentage();
        
        if (actualProgress > expectedProgress + 10) return "ACCELERATING";
        if (actualProgress < expectedProgress - 10) return "DECLINING";
        return "STABLE";
    }
    
    private String calculateTeamSentiment(List<DailyStandupEntry> entries) {
        double avgMood = entries.stream()
            .filter(e -> e.getMoodScore() != null)
            .mapToDouble(DailyStandupEntry::getMoodScore)
            .average().orElse(3.0);
            
        if (avgMood >= 4.0) return "POSITIVE";
        if (avgMood <= 2.5) return "NEGATIVE";
        return "NEUTRAL";
    }
    
    private List<String> identifyRiskFactors(Sprint sprint, List<UserStory> stories, BlockerAnalysisResult blockerAnalysis) {
        List<String> risks = new ArrayList<>();
        
        if (sprint.getRemainingDays() < 3 && sprint.getProgressPercentage() < 70) {
            risks.add("Sprint nearing end with low completion rate");
        }
        
        long blockedStories = stories.stream().filter(UserStory::isBlocked).count();
        if (blockedStories > 0) {
            risks.add(blockedStories + " stories currently blocked");
        }
        
        if (blockerAnalysis.hasHighRiskBlockers()) {
            risks.add("High-risk blockers detected by AI analysis");
        }
        
        return risks;
    }
    
    private List<String> generateRecommendations(Sprint sprint, List<UserStory> stories, 
                                               BlockerAnalysisResult blockerAnalysis, 
                                               Map<String, TeamMemberMetrics> teamMetrics) {
        List<String> recommendations = new ArrayList<>();
        
        // Add AI-generated recommendations
        if (blockerAnalysis.getRecommendations() != null) {
            recommendations.addAll(blockerAnalysis.getRecommendations());
        }
        
        // Add rule-based recommendations
        if (sprint.getProgressPercentage() < 50 && sprint.getRemainingDays() < 5) {
            recommendations.add("Consider reducing sprint scope to ensure deliverable goals");
        }
        
        long lowConfidenceMembers = teamMetrics.values().stream()
            .filter(tm -> tm.getAverageConfidenceLevel() < 3.0)
            .count();
        
        if (lowConfidenceMembers > 1) {
            recommendations.add("Multiple team members have low confidence - consider providing additional support");
        }
        
        return recommendations;
    }
    
    private Map<String, Object> buildKeyMetrics(Sprint sprint, List<UserStory> stories, List<DailyStandupEntry> entries) {
        Map<String, Object> metrics = new HashMap<>();
        
        metrics.put("totalStories", stories.size());
        metrics.put("completedStories", stories.stream().filter(UserStory::isCompleted).count());
        metrics.put("progressPercentage", sprint.getProgressPercentage());
        metrics.put("remainingDays", sprint.getRemainingDays());
        metrics.put("teamSize", entries.stream().map(DailyStandupEntry::getTeamMemberName).distinct().count());
        
        return metrics;
    }
    
    private Map<String, TeamMemberMetrics> calculateTeamMetrics(List<DailyStandupEntry> entries) {
        return entries.stream()
            .collect(Collectors.groupingBy(DailyStandupEntry::getTeamMemberName))
            .entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> {
                    List<DailyStandupEntry> memberEntries = entry.getValue();
                    double avgMood = memberEntries.stream()
                        .filter(e -> e.getMoodScore() != null)
                        .mapToDouble(DailyStandupEntry::getMoodScore)
                        .average().orElse(3.0);
                    double avgConfidence = memberEntries.stream()
                        .filter(e -> e.getConfidenceLevel() != null)
                        .mapToDouble(DailyStandupEntry::getConfidenceLevel)
                        .average().orElse(3.0);
                    
                    TeamMemberMetrics metrics = new TeamMemberMetrics();
                    metrics.setName(entry.getKey());
                    metrics.setAverageMoodScore(avgMood);
                    metrics.setAverageConfidenceLevel(avgConfidence);
                    metrics.setRecentBlockers((int) memberEntries.stream().filter(DailyStandupEntry::hasBlockers).count());
                    
                    return metrics;
                }
            ));
    }
}