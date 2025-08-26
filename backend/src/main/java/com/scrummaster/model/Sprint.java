package com.scrummaster.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Sprint entity representing an agile development sprint.
 * 
 * Core entity for tracking sprint progress, goals, and metrics.
 * Used for burndown charts and sprint analytics.
 */
@Entity
@Table(name = "sprints")
public class Sprint {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Sprint name is required")
    @Column(nullable = false, length = 100)
    private String name;
    
    @Column(length = 500)
    private String goal;
    
    @NotNull(message = "Start date is required")
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;
    
    @NotNull(message = "End date is required")
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SprintStatus status = SprintStatus.PLANNING;
    
    @Column(name = "total_story_points")
    private Integer totalStoryPoints = 0;
    
    @Column(name = "completed_story_points")
    private Integer completedStoryPoints = 0;
    
    @OneToMany(mappedBy = "sprint", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Set<UserStory> userStories = new HashSet<>();
    
    @OneToMany(mappedBy = "sprint", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Set<DailyStandupEntry> dailyEntries = new HashSet<>();
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    // Constructors
    public Sprint() {}
    
    public Sprint(String name, String goal, LocalDate startDate, LocalDate endDate) {
        this.name = name;
        this.goal = goal;
        this.startDate = startDate;
        this.endDate = endDate;
    }
    
    // Business methods
    public double getProgressPercentage() {
        if (totalStoryPoints == null || totalStoryPoints == 0) {
            return 0.0;
        }
        return (double) completedStoryPoints / totalStoryPoints * 100;
    }
    
    public boolean isActive() {
        return status == SprintStatus.ACTIVE;
    }
    
    public int getRemainingDays() {
        return (int) java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), endDate);
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getGoal() { return goal; }
    public void setGoal(String goal) { this.goal = goal; }
    
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    
    public SprintStatus getStatus() { return status; }
    public void setStatus(SprintStatus status) { this.status = status; }
    
    public Integer getTotalStoryPoints() { return totalStoryPoints; }
    public void setTotalStoryPoints(Integer totalStoryPoints) { this.totalStoryPoints = totalStoryPoints; }
    
    public Integer getCompletedStoryPoints() { return completedStoryPoints; }
    public void setCompletedStoryPoints(Integer completedStoryPoints) { this.completedStoryPoints = completedStoryPoints; }
    
    public Set<UserStory> getUserStories() { return userStories; }
    public void setUserStories(Set<UserStory> userStories) { this.userStories = userStories; }
    
    public Set<DailyStandupEntry> getDailyEntries() { return dailyEntries; }
    public void setDailyEntries(Set<DailyStandupEntry> dailyEntries) { this.dailyEntries = dailyEntries; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

enum SprintStatus {
    PLANNING, ACTIVE, COMPLETED, CANCELLED
}