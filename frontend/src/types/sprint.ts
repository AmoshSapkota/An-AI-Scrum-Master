/**
 * TypeScript type definitions for Sprint-related entities.
 * 
 * These types mirror the backend Java entities and provide 
 * type safety for API communication and UI state management.
 */

export interface Sprint {
  id?: number;
  name: string;
  goal?: string;
  startDate: string; // ISO date string
  endDate: string; // ISO date string
  status: SprintStatus;
  totalStoryPoints: number;
  completedStoryPoints: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface UserStory {
  id?: number;
  title: string;
  description?: string;
  storyPoints: number;
  status: StoryStatus;
  priority: Priority;
  assigneeName?: string;
  sprintId?: number;
  createdAt?: string;
  updatedAt?: string;
  completedAt?: string;
}

export interface DailyStandupEntry {
  id?: number;
  teamMemberName: string;
  entryDate: string; // ISO date string
  yesterdayWork?: string;
  todayPlan?: string;
  blockers?: string;
  moodScore?: number; // 1-5 scale
  confidenceLevel?: number; // 1-5 scale
  sprintId: number;
  aiBlockerDetected?: boolean;
  aiRiskLevel?: RiskLevel;
  aiAnalysis?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface TaskUpdate {
  id?: number;
  userStoryId: number;
  updateText: string;
  updateType: UpdateType;
  createdAt: string;
}

// Enums
export enum SprintStatus {
  PLANNING = 'PLANNING',
  ACTIVE = 'ACTIVE',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED'
}

export enum StoryStatus {
  TODO = 'TODO',
  IN_PROGRESS = 'IN_PROGRESS',
  REVIEW = 'REVIEW',
  BLOCKED = 'BLOCKED',
  DONE = 'DONE'
}

export enum Priority {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
  CRITICAL = 'CRITICAL'
}

export enum RiskLevel {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
  CRITICAL = 'CRITICAL'
}

export enum UpdateType {
  PROGRESS = 'PROGRESS',
  BLOCKER = 'BLOCKER',
  COMPLETION = 'COMPLETION',
  NOTE = 'NOTE'
}

// API Response types
export interface ApiResponse<T> {
  data: T;
  message?: string;
  success: boolean;
}

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  currentPage: number;
  size: number;
}

// Dashboard specific types
export interface SprintMetrics {
  totalStories: number;
  completedStories: number;
  blockedStories: number;
  totalStoryPoints: number;
  completedStoryPoints: number;
  progressPercentage: number;
  remainingDays: number;
  teamVelocity: number;
  riskLevel: RiskLevel;
}

export interface BurndownChartData {
  date: string;
  idealProgress: number;
  actualProgress: number;
  remainingPoints: number;
}

export interface TeamMemberMetrics {
  name: string;
  assignedStories: number;
  completedStories: number;
  averageMoodScore: number;
  averageConfidenceLevel: number;
  recentBlockers: number;
  riskLevel: RiskLevel;
}