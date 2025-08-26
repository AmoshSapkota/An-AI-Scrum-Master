package com.scrummaster.service.ai;

import com.scrummaster.dto.BlockerAnalysisResult;
import com.scrummaster.dto.DetectedBlocker;
import com.scrummaster.model.DailyStandupEntry;
import com.scrummaster.model.RiskLevel;
import com.scrummaster.model.Sprint;
import org.springframework.ai.chat.ChatClient;
import org.springframework.ai.chat.ChatResponse;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI-powered service for detecting blockers in agile sprint workflows.
 * 
 * Analyzes daily standup entries, team sentiment, and project context to:
 * - Identify potential blockers before they become critical
 * - Assess risk levels and impact on sprint goals
 * - Generate actionable recommendations for Scrum Masters
 * - Track blocker patterns and team dynamics
 */
@Service
public class BlockerDetectionService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    
    // System prompt that defines the AI's role and analysis approach
    private static final String SYSTEM_PROMPT = """
        You are an expert AI Scrum Master assistant specializing in agile workflow analysis.
        
        Your primary responsibilities:
        1. Analyze daily standup entries to identify potential blockers and risks
        2. Assess team sentiment and confidence levels for early warning signs
        3. Categorize blockers by type (TECHNICAL, PROCESS, DEPENDENCY, RESOURCE)
        4. Provide actionable recommendations for Scrum Masters
        
        Analysis Guidelines:
        - Focus on patterns across multiple days and team members
        - Consider both explicit blockers mentioned and implicit concerns
        - Pay attention to declining confidence/mood scores
        - Look for recurring themes that could indicate systemic issues
        - Assess impact based on number of affected team members and sprint goals
        
        Risk Level Assessment:
        - CRITICAL: Immediate sprint failure risk, multiple team members affected
        - HIGH: Significant delay risk, sprint goal at risk
        - MEDIUM: Potential delays, single team member or story affected
        - LOW: Minor issues, easily resolvable
        
        Response Format: Always respond with valid JSON matching this structure:
        {
          "blockers": [
            {
              "description": "Brief description of the blocker",
              "riskLevel": "HIGH|MEDIUM|LOW|CRITICAL",
              "affectedTeamMembers": ["Name1", "Name2"],
              "recommendation": "Specific actionable recommendation",
              "confidence": 0.85,
              "category": "TECHNICAL|PROCESS|DEPENDENCY|RESOURCE",
              "durationDays": 3
            }
          ],
          "overallRiskLevel": "HIGH|MEDIUM|LOW|CRITICAL",
          "recommendations": [
            "General recommendation 1",
            "General recommendation 2"
          ]
        }
        """;

    @Autowired
    public BlockerDetectionService(ChatClient chatClient) {
        this.chatClient = chatClient;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Analyzes recent standup entries to detect potential blockers.
     * 
     * @param standupEntries Recent standup entries to analyze
     * @param sprint Current sprint context for goal-oriented analysis
     * @return Comprehensive blocker analysis with recommendations
     */
    public BlockerAnalysisResult analyzeBlockers(List<DailyStandupEntry> standupEntries, Sprint sprint) {
        try {
            // Prepare context data for AI analysis
            String analysisContext = buildAnalysisContext(standupEntries, sprint);
            
            // Create the prompt with system context and user data
            List<Message> messages = Arrays.asList(
                new SystemMessage(SYSTEM_PROMPT),
                new UserMessage(analysisContext)
            );
            
            Prompt prompt = new Prompt(messages);
            
            // Get AI analysis
            ChatResponse response = chatClient.call(prompt);
            String aiResponse = response.getResult().getOutput().getContent();
            
            // Parse AI response into structured result
            return parseAiResponse(aiResponse, standupEntries.size());
            
        } catch (Exception e) {
            // Fallback to rule-based analysis if AI fails
            return performRuleBasedAnalysis(standupEntries, sprint);
        }
    }

    /**
     * Builds comprehensive context for AI analysis including sprint goals,
     * team sentiment trends, and structured standup data.
     */
    private String buildAnalysisContext(List<DailyStandupEntry> entries, Sprint sprint) {
        StringBuilder context = new StringBuilder();
        
        // Sprint context
        context.append("=== SPRINT CONTEXT ===\n");
        context.append("Sprint: ").append(sprint.getName()).append("\n");
        context.append("Goal: ").append(sprint.getGoal()).append("\n");
        context.append("Timeline: ").append(sprint.getStartDate()).append(" to ").append(sprint.getEndDate()).append("\n");
        context.append("Days remaining: ").append(sprint.getRemainingDays()).append("\n");
        context.append("Progress: ").append(String.format("%.1f%%", sprint.getProgressPercentage())).append("\n\n");
        
        // Team sentiment overview
        context.append("=== TEAM SENTIMENT TRENDS ===\n");
        Map<String, List<DailyStandupEntry>> memberEntries = entries.stream()
            .collect(Collectors.groupingBy(DailyStandupEntry::getTeamMemberName));
            
        memberEntries.forEach((member, memberStandups) -> {
            double avgMood = memberStandups.stream()
                .mapToInt(e -> e.getMoodScore() != null ? e.getMoodScore() : 3)
                .average().orElse(3.0);
            double avgConfidence = memberStandups.stream()
                .mapToInt(e -> e.getConfidenceLevel() != null ? e.getConfidenceLevel() : 3)
                .average().orElse(3.0);
                
            context.append(String.format("%s: Mood %.1f/5, Confidence %.1f/5\n", member, avgMood, avgConfidence));
        });
        context.append("\n");
        
        // Detailed standup entries
        context.append("=== DAILY STANDUP ENTRIES ===\n");
        entries.stream()
            .sorted(Comparator.comparing(DailyStandupEntry::getEntryDate).reversed())
            .forEach(entry -> {
                context.append(String.format("Date: %s | Member: %s\n", 
                    entry.getEntryDate().format(DateTimeFormatter.ISO_LOCAL_DATE),
                    entry.getTeamMemberName()));
                    
                if (entry.getYesterdayWork() != null && !entry.getYesterdayWork().trim().isEmpty()) {
                    context.append("Yesterday: ").append(entry.getYesterdayWork()).append("\n");
                }
                if (entry.getTodayPlan() != null && !entry.getTodayPlan().trim().isEmpty()) {
                    context.append("Today: ").append(entry.getTodayPlan()).append("\n");
                }
                if (entry.hasBlockers()) {
                    context.append("⚠️ BLOCKERS: ").append(entry.getBlockers()).append("\n");
                }
                if (entry.getMoodScore() != null) {
                    context.append("Mood: ").append(entry.getMoodScore()).append("/5 | ");
                }
                if (entry.getConfidenceLevel() != null) {
                    context.append("Confidence: ").append(entry.getConfidenceLevel()).append("/5");
                }
                context.append("\n---\n");
            });
            
        return context.toString();
    }

    /**
     * Parses AI response JSON into structured BlockerAnalysisResult.
     */
    private BlockerAnalysisResult parseAiResponse(String aiResponse, int dataPoints) {
        try {
            JsonNode jsonResponse = objectMapper.readTree(aiResponse);
            
            BlockerAnalysisResult.Builder resultBuilder = BlockerAnalysisResult.builder()
                .dataPointsAnalyzed(dataPoints);
            
            // Parse blockers
            List<DetectedBlocker> blockers = new ArrayList<>();
            JsonNode blockersNode = jsonResponse.get("blockers");
            if (blockersNode != null && blockersNode.isArray()) {
                for (JsonNode blockerNode : blockersNode) {
                    DetectedBlocker blocker = new DetectedBlocker();
                    blocker.setDescription(blockerNode.get("description").asText());
                    blocker.setRiskLevel(RiskLevel.valueOf(blockerNode.get("riskLevel").asText()));
                    blocker.setRecommendation(blockerNode.get("recommendation").asText());
                    blocker.setConfidence(blockerNode.get("confidence").asDouble());
                    blocker.setCategory(blockerNode.get("category").asText());
                    blocker.setDurationDays(blockerNode.get("durationDays").asInt());
                    
                    // Parse affected team members
                    List<String> affectedMembers = new ArrayList<>();
                    JsonNode membersNode = blockerNode.get("affectedTeamMembers");
                    if (membersNode != null && membersNode.isArray()) {
                        membersNode.forEach(member -> affectedMembers.add(member.asText()));
                    }
                    blocker.setAffectedTeamMembers(affectedMembers);
                    
                    blockers.add(blocker);
                }
            }
            resultBuilder.blockers(blockers);
            
            // Parse overall risk level
            String overallRisk = jsonResponse.get("overallRiskLevel").asText();
            resultBuilder.overallRiskLevel(RiskLevel.valueOf(overallRisk));
            
            // Parse recommendations
            List<String> recommendations = new ArrayList<>();
            JsonNode recommendationsNode = jsonResponse.get("recommendations");
            if (recommendationsNode != null && recommendationsNode.isArray()) {
                recommendationsNode.forEach(rec -> recommendations.add(rec.asText()));
            }
            resultBuilder.recommendations(recommendations);
            
            // Calculate confidence score based on individual blocker confidences
            double avgConfidence = blockers.stream()
                .mapToDouble(DetectedBlocker::getConfidence)
                .average().orElse(0.5);
            resultBuilder.confidenceScore(avgConfidence);
            
            return resultBuilder.build();
            
        } catch (Exception e) {
            // If JSON parsing fails, return a low-confidence result
            return BlockerAnalysisResult.builder()
                .overallRiskLevel(RiskLevel.LOW)
                .confidenceScore(0.3)
                .blockers(new ArrayList<>())
                .recommendations(Arrays.asList("Unable to complete AI analysis. Please review manually."))
                .dataPointsAnalyzed(dataPoints)
                .build();
        }
    }

    /**
     * Fallback rule-based analysis when AI is unavailable.
     * Uses heuristics to detect obvious blockers and patterns.
     */
    private BlockerAnalysisResult performRuleBasedAnalysis(List<DailyStandupEntry> entries, Sprint sprint) {
        List<DetectedBlocker> blockers = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        
        // Rule 1: Explicit blocker mentions
        long explicitBlockers = entries.stream().mapToLong(entry -> entry.hasBlockers() ? 1 : 0).sum();
        if (explicitBlockers > 0) {
            DetectedBlocker blocker = new DetectedBlocker();
            blocker.setDescription("Team members have explicitly mentioned blockers");
            blocker.setRiskLevel(explicitBlockers > 2 ? RiskLevel.HIGH : RiskLevel.MEDIUM);
            blocker.setConfidence(0.9);
            blocker.setCategory("GENERAL");
            blocker.setRecommendation("Review and prioritize resolution of mentioned blockers");
            blockers.add(blocker);
        }
        
        // Rule 2: Low team sentiment
        double avgMood = entries.stream()
            .filter(e -> e.getMoodScore() != null)
            .mapToDouble(DailyStandupEntry::getMoodScore)
            .average().orElse(3.0);
            
        if (avgMood < 2.5) {
            DetectedBlocker blocker = new DetectedBlocker();
            blocker.setDescription("Team morale is below average");
            blocker.setRiskLevel(RiskLevel.MEDIUM);
            blocker.setConfidence(0.7);
            blocker.setCategory("PROCESS");
            blocker.setRecommendation("Consider team retrospective to address morale issues");
            blockers.add(blocker);
        }
        
        // Rule 3: Low confidence levels
        double avgConfidence = entries.stream()
            .filter(e -> e.getConfidenceLevel() != null)
            .mapToDouble(DailyStandupEntry::getConfidenceLevel)
            .average().orElse(3.0);
            
        if (avgConfidence < 2.5) {
            recommendations.add("Team confidence is low - consider scope adjustment or additional support");
        }
        
        // Determine overall risk
        RiskLevel overallRisk = blockers.stream()
            .map(DetectedBlocker::getRiskLevel)
            .max(Comparator.comparing(Enum::ordinal))
            .orElse(RiskLevel.LOW);
            
        return BlockerAnalysisResult.builder()
            .blockers(blockers)
            .overallRiskLevel(overallRisk)
            .confidenceScore(0.6) // Rule-based analysis has moderate confidence
            .recommendations(recommendations)
            .dataPointsAnalyzed(entries.size())
            .build();
    }

    /**
     * Analyzes blocker trends over time to identify escalating issues.
     */
    public Map<String, Object> analyzeBlockerTrends(List<DailyStandupEntry> historicalEntries) {
        Map<String, Object> trends = new HashMap<>();
        
        // Group entries by date for trend analysis
        Map<LocalDate, List<DailyStandupEntry>> entriesByDate = historicalEntries.stream()
            .collect(Collectors.groupingBy(DailyStandupEntry::getEntryDate));
            
        // Calculate daily blocker counts
        List<Integer> dailyBlockerCounts = entriesByDate.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> (int) entry.getValue().stream().filter(DailyStandupEntry::hasBlockers).count())
            .collect(Collectors.toList());
            
        trends.put("dailyBlockerCounts", dailyBlockerCounts);
        trends.put("trendDirection", calculateTrendDirection(dailyBlockerCounts));
        trends.put("averageBlockersPerDay", dailyBlockerCounts.stream().mapToInt(Integer::intValue).average().orElse(0.0));
        
        return trends;
    }
    
    private String calculateTrendDirection(List<Integer> values) {
        if (values.size() < 3) return "INSUFFICIENT_DATA";
        
        int increasing = 0;
        int decreasing = 0;
        
        for (int i = 1; i < values.size(); i++) {
            if (values.get(i) > values.get(i-1)) increasing++;
            else if (values.get(i) < values.get(i-1)) decreasing++;
        }
        
        if (increasing > decreasing) return "INCREASING";
        else if (decreasing > increasing) return "DECREASING";
        else return "STABLE";
    }
}