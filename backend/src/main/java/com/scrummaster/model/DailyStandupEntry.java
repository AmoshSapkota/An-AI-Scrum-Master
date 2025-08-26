package com.scrummaster.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Daily standup entry for team member updates.
 * 
 * Captures what team members did yesterday, plan for today, and any blockers.
 * This data feeds into AI-powered blocker detection and sprint insights.
 */
@Entity
@Table(name = "daily_standup_entries", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"team_member_name", "entry_date", "sprint_id"})
})
public class DailyStandupEntry {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Team member name is required")
    @Column(name = "team_member_name", nullable = false, length = 100)
    private String teamMemberName;
    
    @NotNull(message = "Entry date is required")
    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;
    
    @Column(name = "yesterday_work", columnDefinition = "TEXT")
    private String yesterdayWork;
    
    @Column(name = "today_plan", columnDefinition = "TEXT")
    private String todayPlan;
    
    @Column(name = "blockers", columnDefinition = "TEXT")
    private String blockers;
    
    @Column(name = "mood_score")
    private Integer moodScore; // 1-5 scale for team sentiment analysis
    
    @Column(name = "confidence_level")
    private Integer confidenceLevel; // 1-5 scale for delivery confidence
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sprint_id", nullable = false)
    private Sprint sprint;
    
    @Column(name = "ai_blocker_detected")
    private Boolean aiBlockerDetected = false;
    
    @Column(name = "ai_risk_level")
    @Enumerated(EnumType.STRING)
    private RiskLevel aiRiskLevel = RiskLevel.LOW;
    
    @Column(name = "ai_analysis", columnDefinition = "TEXT")
    private String aiAnalysis;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (entryDate == null) {
            entryDate = LocalDate.now();
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    // Constructors
    public DailyStandupEntry() {}
    
    public DailyStandupEntry(String teamMemberName, Sprint sprint) {
        this.teamMemberName = teamMemberName;
        this.sprint = sprint;
        this.entryDate = LocalDate.now();
    }
    
    // Business methods
    public boolean hasBlockers() {
        return blockers != null && !blockers.trim().isEmpty();
    }
    
    public boolean isHighRisk() {
        return aiRiskLevel == RiskLevel.HIGH || aiRiskLevel == RiskLevel.CRITICAL;
    }
    
    public String getSentimentIndicator() {
        if (moodScore == null) return "UNKNOWN";
        if (moodScore <= 2) return "LOW";
        if (moodScore >= 4) return "HIGH";
        return "MEDIUM";
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getTeamMemberName() { return teamMemberName; }
    public void setTeamMemberName(String teamMemberName) { this.teamMemberName = teamMemberName; }
    
    public LocalDate getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }
    
    public String getYesterdayWork() { return yesterdayWork; }
    public void setYesterdayWork(String yesterdayWork) { this.yesterdayWork = yesterdayWork; }
    
    public String getTodayPlan() { return todayPlan; }
    public void setTodayPlan(String todayPlan) { this.todayPlan = todayPlan; }
    
    public String getBlockers() { return blockers; }
    public void setBlockers(String blockers) { this.blockers = blockers; }
    
    public Integer getMoodScore() { return moodScore; }
    public void setMoodScore(Integer moodScore) { this.moodScore = moodScore; }
    
    public Integer getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(Integer confidenceLevel) { this.confidenceLevel = confidenceLevel; }
    
    public Sprint getSprint() { return sprint; }
    public void setSprint(Sprint sprint) { this.sprint = sprint; }
    
    public Boolean getAiBlockerDetected() { return aiBlockerDetected; }
    public void setAiBlockerDetected(Boolean aiBlockerDetected) { this.aiBlockerDetected = aiBlockerDetected; }
    
    public RiskLevel getAiRiskLevel() { return aiRiskLevel; }
    public void setAiRiskLevel(RiskLevel aiRiskLevel) { this.aiRiskLevel = aiRiskLevel; }
    
    public String getAiAnalysis() { return aiAnalysis; }
    public void setAiAnalysis(String aiAnalysis) { this.aiAnalysis = aiAnalysis; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

enum RiskLevel {
    LOW, MEDIUM, HIGH, CRITICAL
}