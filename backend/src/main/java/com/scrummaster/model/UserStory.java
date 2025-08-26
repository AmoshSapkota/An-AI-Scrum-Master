package com.scrummaster.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * User Story entity representing agile user stories/backlog items.
 * 
 * Tracks story progress, effort estimation, and completion status.
 * Used for sprint planning and burndown chart calculations.
 */
@Entity
@Table(name = "user_stories")
public class UserStory {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Story title is required")
    @Column(nullable = false, length = 200)
    private String title;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Positive(message = "Story points must be positive")
    @Column(name = "story_points")
    private Integer storyPoints;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StoryStatus status = StoryStatus.TODO;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority = Priority.MEDIUM;
    
    @Column(name = "assignee_name", length = 100)
    private String assigneeName;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sprint_id")
    private Sprint sprint;
    
    @OneToMany(mappedBy = "userStory", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Set<TaskUpdate> taskUpdates = new HashSet<>();
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        if (status == StoryStatus.DONE && completedAt == null) {
            completedAt = LocalDateTime.now();
        }
    }
    
    // Constructors
    public UserStory() {}
    
    public UserStory(String title, String description, Integer storyPoints) {
        this.title = title;
        this.description = description;
        this.storyPoints = storyPoints;
    }
    
    // Business methods
    public boolean isCompleted() {
        return status == StoryStatus.DONE;
    }
    
    public boolean isInProgress() {
        return status == StoryStatus.IN_PROGRESS;
    }
    
    public boolean isBlocked() {
        return status == StoryStatus.BLOCKED;
    }
    
    public double getCompletionRatio() {
        switch (status) {
            case DONE: return 1.0;
            case IN_PROGRESS: return 0.5;
            case REVIEW: return 0.8;
            default: return 0.0;
        }
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public Integer getStoryPoints() { return storyPoints; }
    public void setStoryPoints(Integer storyPoints) { this.storyPoints = storyPoints; }
    
    public StoryStatus getStatus() { return status; }
    public void setStatus(StoryStatus status) { this.status = status; }
    
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    
    public String getAssigneeName() { return assigneeName; }
    public void setAssigneeName(String assigneeName) { this.assigneeName = assigneeName; }
    
    public Sprint getSprint() { return sprint; }
    public void setSprint(Sprint sprint) { this.sprint = sprint; }
    
    public Set<TaskUpdate> getTaskUpdates() { return taskUpdates; }
    public void setTaskUpdates(Set<TaskUpdate> taskUpdates) { this.taskUpdates = taskUpdates; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}

enum StoryStatus {
    TODO, IN_PROGRESS, REVIEW, BLOCKED, DONE
}

enum Priority {
    LOW, MEDIUM, HIGH, CRITICAL
}