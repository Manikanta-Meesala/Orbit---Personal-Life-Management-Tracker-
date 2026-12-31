export type ClockFormat = '12H' | '24H'
export type ThemeMode = 'LIGHT' | 'DARK' | 'SYSTEM'

export interface PageResponse<T> {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
  hasNext: boolean
}

export interface UserSummary {
  id: string
  email: string
  fullName: string
  role: string
  createdAt: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: string
  expiresInSeconds: number
  user: UserSummary
}

export interface UserPreferences {
  timezone: string
  dateFormat: string
  clockFormat: ClockFormat
  themeMode: ThemeMode
  accentColor: string
  defaultStudyMinutes: number
  defaultBreakMinutes: number
  dailyStartTime: string
  dailyEndTime: string
  weeklyRestDays: string
  notificationsEnabled: boolean
  aiProcessingConsent: boolean
}

export interface UserModule {
  moduleKey: string
  enabled: boolean
}

export interface UserProfile extends UserSummary {
  preferences: UserPreferences
  modules: UserModule[]
}

export interface LifeArea {
  id: string
  name: string
  description: string | null
  icon: string
  color: string
  priority: number
  sortOrder: number
  isDefault: boolean
  archived: boolean
  goalsCount: number
  activitiesCount: number
  completedActivitiesCount: number
  habitsCount: number
  createdAt: string
  updatedAt: string
}

export type GoalHorizon = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY' | 'LONG_TERM'
export type PriorityLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export type GoalStatus = 'ACTIVE' | 'PAUSED' | 'COMPLETED' | 'ARCHIVED'

export interface GoalMilestone {
  id: string
  goalId: string
  title: string
  description: string | null
  dueDate: string | null
  completed: boolean
  completedAt: string | null
  sortOrder: number
}

export interface GoalPrediction {
  goalId: string
  assessment: 'COMPLETED' | 'ON_TRACK' | 'AT_RISK' | 'OVERDUE' | 'NO_DEADLINE'
  progressPercent: number
  daysRemaining: number | null
  requiredDailyProgressPct: number | null
  projectedCompletionDate: string | null
  message: string
}

export interface Goal {
  id: string
  lifeAreaId: string | null
  title: string
  description: string | null
  horizon: GoalHorizon
  priority: PriorityLevel
  status: GoalStatus
  startDate: string | null
  targetDate: string | null
  targetValue: number | null
  currentValue: number
  targetUnit: string | null
  progressPercent: number
  milestones: GoalMilestone[]
  prediction: GoalPrediction
  createdAt: string
  updatedAt: string
}

export type TrackingType =
  | 'SIMPLE'
  | 'DURATION'
  | 'COUNT'
  | 'REPETITION'
  | 'WEIGHT_MEASUREMENT'
  | 'TOPIC_PROGRESS'
  | 'CUSTOM'

export type ActivityStatus = 'PENDING' | 'IN_PROGRESS' | 'PARTIAL' | 'COMPLETED' | 'SKIPPED'

export interface Activity {
  id: string
  lifeAreaId: string | null
  categoryId: string | null
  goalId: string | null
  recurringRuleId: string | null
  name: string
  description: string | null
  scheduledDate: string | null
  startTime: string | null
  endTime: string | null
  estimatedMinutes: number
  actualMinutes: number
  priority: PriorityLevel
  trackingType: TrackingType
  targetValue: number | null
  achievedValue: number | null
  targetUnit: string | null
  customConfigJson: string | null
  status: ActivityStatus
  completedAt: string | null
  notes: string | null
  createdAt: string
  updatedAt: string
}

export type HabitType = 'YES_NO' | 'NUMERICAL' | 'DURATION' | 'WEEKLY_TARGET'
export type HabitFrequency = 'DAILY' | 'WEEKLY' | 'CUSTOM'
export type HabitLogStatus = 'COMPLETED' | 'SKIPPED' | 'REST' | 'MISSED'

export interface HabitLog {
  id: string
  habitId: string
  logDate: string
  status: HabitLogStatus
  value: number
  notes: string | null
}

export interface Habit {
  id: string
  lifeAreaId: string | null
  name: string
  description: string | null
  habitType: HabitType
  frequency: HabitFrequency
  targetValue: number
  targetUnit: string | null
  weeklyTarget: number
  scheduledDays: string | null
  restDays: string | null
  reminderTime: string | null
  startDate: string
  archived: boolean
  currentStreak: number
  longestStreak: number
  consistency30DayPct: number
  todayLog: HabitLog | null
  recent7Days: HabitLog[]
  createdAt: string
  updatedAt: string
}

export interface DashboardDailyMetrics {
  plannedActivities: number
  completedActivities: number
  plannedMinutes: number
  actualMinutes: number
  activeRoadmaps: number
  activeGoals: number
  completedGoals: number
  habitsTotal: number
  habitsCompleted: number
  sleepHoursLastNight: number | null
  workoutMinutesToday: number
}

export interface UpcomingDeadline {
  id: string
  title: string
  type: string
  targetDate: string
  progressPercent: number
  priority: PriorityLevel
}

export interface DashboardSummary {
  date: string
  timezone: string
  serverTimeUtc: string
  fullName: string
  enabledModuleCount: number
  totalModuleCount: number
  layoutJson: string
  metrics: DashboardDailyMetrics
  todaySchedule: Activity[]
  upcomingDeadlines: UpcomingDeadline[]
  reminders: unknown[]
}

export interface ProblemDetailError {
  title?: string
  status?: number
  detail?: string
  code?: string
  errors?: Record<string, string>
}

export type RoadmapItemStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED'

export interface RoadmapSummary {
  id: string
  lifeAreaId: string | null
  goalId: string | null
  sourceDocumentId: string | null
  name: string
  description: string | null
  category: string | null
  startDate: string | null
  deadline: string | null
  priority: PriorityLevel
  status: 'ACTIVE' | 'PAUSED' | 'COMPLETED' | 'ARCHIVED'
  estimatedMinutes: number
  actualMinutes: number
  progressPercent: number
  topicCount: number
  completedTopicCount: number
  createdAt: string
  updatedAt: string
}

export interface LearningTaskNode {
  id: string
  topicId: string
  subtopicId: string | null
  title: string
  taskType: string
  estimatedMinutes: number
  status: RoadmapItemStatus
  sortOrder: number
}

export interface SubtopicNode {
  id: string
  topicId: string
  name: string
  estimatedMinutes: number
  status: RoadmapItemStatus
  sortOrder: number
}

export interface TopicNode {
  id: string
  subjectId: string
  name: string
  description: string | null
  estimatedMinutes: number
  actualMinutes: number
  practiceRequired: boolean
  revisionRequired: boolean
  deadline: string | null
  status: RoadmapItemStatus
  sortOrder: number
  subtopics: SubtopicNode[]
  tasks: LearningTaskNode[]
}

export interface SubjectNode {
  id: string
  phaseId: string
  name: string
  description: string | null
  estimatedMinutes: number
  deadline: string | null
  sortOrder: number
  topics: TopicNode[]
}

export interface PhaseNode {
  id: string
  roadmapId: string
  name: string
  description: string | null
  estimatedMinutes: number
  deadline: string | null
  sortOrder: number
  subjects: SubjectNode[]
}

export interface RoadmapTree {
  roadmap: RoadmapSummary
  phases: PhaseNode[]
  dependencies: {
    id: string
    roadmapId: string
    sourceType: string
    sourceId: string
    dependsOnType: string
    dependsOnId: string
  }[]
}

export interface ParsedTask {
  title: string
  taskType: string
  estimatedMinutes: number
}

export interface ParsedSubtopic {
  name: string
  estimatedMinutes: number
  tasks: ParsedTask[]
}

export interface ParsedTopic {
  name: string
  estimatedMinutes: number
  practiceRequired: boolean
  revisionRequired: boolean
  deadline: string | null
  subtopics: ParsedSubtopic[]
  tasks: ParsedTask[]
}

export interface ParsedSubject {
  name: string
  topics: ParsedTopic[]
}

export interface ParsedPhase {
  name: string
  subjects: ParsedSubject[]
}

export interface ParsedRoadmapPreview {
  roadmapName: string
  description: string | null
  category: string | null
  deadline: string | null
  phases: ParsedPhase[]
}

export interface ImportedDocument {
  id: string
  originalFilename: string
  mimeType: string
  sizeBytes: number
  sha256Hash: string
  extractionStatus: string
  extractionMethod: string
  duplicateDetected: boolean
  committedRoadmapId: string | null
  preview: ParsedRoadmapPreview | null
  warnings: string[]
  createdAt: string
}

export type SchedulingStrategy =
  | 'BALANCED'
  | 'DEADLINE_FOCUSED'
  | 'PRIORITY_FOCUSED'
  | 'LEARNING_FOCUSED'
  | 'FITNESS_FOCUSED'
  | 'CUSTOM'

export type ScheduleItemStatus = 'PLANNED' | 'IN_PROGRESS' | 'PARTIAL' | 'COMPLETED' | 'SKIPPED'

export interface SchedulePreferences {
  wakeTime: string
  bedTime: string
  maxSessionMinutes: number
  breakMinutes: number
  defaultStrategy: SchedulingStrategy
  weeklyHolidays: string
  studyWindowStart: string | null
  studyWindowEnd: string | null
  workoutWindowStart: string | null
  workoutWindowEnd: string | null
  weightPriority: number
  weightDeadline: number
  weightMissed: number
  weightRevision: number
  weightBalance: number
}

export interface FixedCommitment {
  id: string
  lifeAreaId: string | null
  title: string
  category: string
  daysOfWeek: string
  startTime: string
  endTime: string
  active: boolean
}

export interface ScheduleItem {
  id: string
  dailyScheduleId: string
  activityId: string | null
  topicId: string | null
  lifeAreaId: string | null
  title: string
  category: string
  startTime: string
  endTime: string
  plannedMinutes: number
  actualMinutes: number
  priority: PriorityLevel
  status: ScheduleItemStatus
  sourceType: string
  generatedBy: string
  locked: boolean
  reason: string | null
  notes: string | null
  sortOrder: number
}

export interface ScheduleConflict {
  type: string
  message: string
  itemAId: string | null
  itemBId: string | null
}

export interface ScheduleOverflow {
  title: string
  sourceType: string
  estimatedMinutes: number
  reason: string
}

export interface DailySchedule {
  id: string | null
  scheduleDate: string
  strategy: SchedulingStrategy
  generatedAt: string | null
  totalPlannedMinutes: number
  totalActualMinutes: number
  completionPercent: number
  items: ScheduleItem[]
  conflicts: ScheduleConflict[]
  overflow: ScheduleOverflow[]
}

export interface RescheduleSuggestion {
  sourceItemId: string
  title: string
  suggestedDate: string
  suggestedStartTime: string
  suggestedEndTime: string
  durationMinutes: number
  reason: string
}
