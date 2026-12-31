import { useEffect, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import {
  Bell,
  CalendarClock,
  CheckCircle2,
  Clock,
  Dumbbell,
  Map,
  Moon,
  Settings,
  Target,
} from 'lucide-react'
import { EmptyState, ErrorState, LoadingSkeleton } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { useAuth } from '@/contexts/AuthContext'
import { RecommendationsCard } from '@/features/dashboard/RecommendationsCard'
import { apiRequest } from '@/lib/api-client'
import { formatDateLong, formatDurationMinutes, formatTimeNow } from '@/lib/time'
import { getGreeting } from '@/lib/utils'
import type { DashboardSummary } from '@/types/api'

export function DashboardPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const timezone = user?.preferences?.timezone ?? 'Asia/Kolkata'
  const clockFormat = user?.preferences?.clockFormat ?? '12H'

  const [nowClock, setNowClock] = useState(() => formatTimeNow(timezone, clockFormat))

  useEffect(() => {
    setNowClock(formatTimeNow(timezone, clockFormat))
    const timer = window.setInterval(() => {
      setNowClock(formatTimeNow(timezone, clockFormat))
    }, 1000)
    return () => window.clearInterval(timer)
  }, [timezone, clockFormat])

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['dashboard-summary'],
    queryFn: () => apiRequest<DashboardSummary>('/dashboard/summary'),
  })

  if (isLoading) {
    return (
      <div className="space-y-6">
        <LoadingSkeleton rows={4} />
      </div>
    )
  }

  if (isError || !data) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Could not load dashboard summary.'}
        onRetry={() => void refetch()}
      />
    )
  }

  const m = data.metrics
  const completionPct =
    m.plannedActivities > 0 ? Math.round((m.completedActivities / m.plannedActivities) * 100) : 0

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="text-xs font-medium text-muted-foreground">{formatDateLong(timezone)}</p>
          <h2 className="mt-1 text-2xl font-semibold tracking-tight text-foreground">
            {getGreeting(timezone)}, {data.fullName.split(' ')[0]}
          </h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Live metrics calculated directly from your database records.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <div className="rounded-control border border-border bg-surface px-3 py-1.5 text-right">
            <p className="text-[10px] uppercase tracking-wider text-muted-foreground">{timezone}</p>
            <p className="text-sm font-semibold tabular-nums text-foreground">{nowClock}</p>
          </div>
          <Button variant="outline" size="sm" onClick={() => navigate('/settings')}>
            <Settings className="h-3.5 w-3.5" />
            Customize
          </Button>
        </div>
      </div>

      {/* Real-DB KPI Row */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-4">
        <Card>
          <CardHeader className="pb-2">
            <CardDescription className="flex items-center justify-between">
              <span>Daily Progress</span>
              <CheckCircle2 className="h-4 w-4 text-primary" />
            </CardDescription>
            <CardTitle className="text-2xl font-semibold tabular-nums">{completionPct}%</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-xs text-muted-foreground tabular-nums">
              {m.completedActivities} of {m.plannedActivities} activities completed
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardDescription className="flex items-center justify-between">
              <span>Planned vs Actual</span>
              <Clock className="h-4 w-4 text-primary" />
            </CardDescription>
            <CardTitle className="text-2xl font-semibold tabular-nums">
              {formatDurationMinutes(m.actualMinutes)}
            </CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-xs text-muted-foreground tabular-nums">
              of {formatDurationMinutes(m.plannedMinutes)} planned today
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardDescription className="flex items-center justify-between">
              <span>Goals</span>
              <Target className="h-4 w-4 text-primary" />
            </CardDescription>
            <CardTitle className="text-2xl font-semibold tabular-nums">{m.activeGoals}</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-xs text-muted-foreground tabular-nums">
              {m.completedGoals} completed · {m.activeRoadmaps} roadmaps
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardDescription className="flex items-center justify-between">
              <span>Habits Today</span>
              <Map className="h-4 w-4 text-success" />
            </CardDescription>
            <CardTitle className="text-2xl font-semibold tabular-nums">
              {m.habitsCompleted}
              <span className="text-sm font-normal text-muted-foreground">/{m.habitsTotal}</span>
            </CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-xs text-muted-foreground">
              {data.enabledModuleCount}/{data.totalModuleCount} modules active
            </p>
          </CardContent>
        </Card>
      </div>

      {/* Main Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        <Card className="lg:col-span-2">
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle>Today&apos;s Activities</CardTitle>
              <CardDescription>Real activities scheduled for {data.date}</CardDescription>
            </div>
            <Button size="sm" variant="outline" onClick={() => navigate('/activities')}>
              View all
            </Button>
          </CardHeader>
          <CardContent>
            {data.todaySchedule.length === 0 ? (
              <EmptyState
                icon={CalendarClock}
                title="No activities scheduled today"
                description="Add activities for today to track planned vs actual progress."
                actionLabel="Add activity"
                onAction={() => navigate('/activities')}
              />
            ) : (
              <div className="space-y-2">
                {data.todaySchedule.map((act) => (
                  <div
                    key={act.id}
                    className="flex items-center justify-between rounded-control border border-border px-3 py-2.5"
                  >
                    <div className="min-w-0">
                      <p
                        className={`truncate text-sm font-medium ${
                          act.status === 'COMPLETED' ? 'line-through text-muted-foreground' : ''
                        }`}
                      >
                        {act.name}
                      </p>
                      <p className="text-xs text-muted-foreground tabular-nums">
                        {formatDurationMinutes(act.estimatedMinutes)} est. · {act.priority}
                      </p>
                    </div>
                    <Badge
                      variant={
                        act.status === 'COMPLETED'
                          ? 'success'
                          : act.status === 'IN_PROGRESS'
                            ? 'default'
                            : 'danger'
                      }
                    >
                      {act.status.replace('_', ' ')}
                    </Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle>Upcoming Deadlines</CardTitle>
              <CardDescription>Active goals with target dates</CardDescription>
            </div>
            <Button size="sm" variant="ghost" onClick={() => navigate('/goals')}>
              Goals
            </Button>
          </CardHeader>
          <CardContent>
            {data.upcomingDeadlines.length === 0 ? (
              <EmptyState
                icon={Bell}
                title="No upcoming deadlines"
                description="Create a goal with a target date to track it here."
                actionLabel="Create goal"
                onAction={() => navigate('/goals')}
              />
            ) : (
              <div className="space-y-2.5">
                {data.upcomingDeadlines.map((d) => (
                  <div
                    key={d.id}
                    className="rounded-control border border-border px-3 py-2.5 space-y-1.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <p className="truncate text-sm font-medium">{d.title}</p>
                      <Badge variant="danger" className="tabular-nums">
                        {d.progressPercent}%
                      </Badge>
                    </div>
                    <div className="h-1.5 w-full rounded-full bg-surface-muted overflow-hidden">
                      <div
                        className="h-full rounded-full bg-danger"
                        style={{ width: `${d.progressPercent}%` }}
                      />
                    </div>
                    <p className="text-[11px] font-medium text-danger tabular-nums">
                      Due {d.targetDate} · {d.priority}
                    </p>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Wellness / Fitness / Sleep Snapshot */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center gap-2">
              <Dumbbell className="h-4 w-4 text-primary" />
              Fitness Summary
            </CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-lg font-semibold tabular-nums">
              {formatDurationMinutes(m.workoutMinutesToday)}
            </p>
            <p className="mt-1 text-xs text-muted-foreground">
              Workout &amp; bodybuilding tracker arrives in Milestone 5.
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center gap-2">
              <Moon className="h-4 w-4 text-primary" />
              Sleep Summary
            </CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-lg font-semibold tabular-nums">
              {m.sleepHoursLastNight != null ? `${m.sleepHoursLastNight.toFixed(1)}h` : '—'}
            </p>
            <p className="mt-1 text-xs text-muted-foreground">
              No sleep record entered yet. ORBIT never fabricates sleep data.
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-success" />
              Habit Completion
            </CardTitle>
          </CardHeader>
          <CardContent className="flex items-center justify-between">
            <div>
              <p className="text-lg font-semibold tabular-nums">
                {m.habitsCompleted}/{m.habitsTotal}
              </p>
              <p className="mt-1 text-xs text-muted-foreground">Completed today</p>
            </div>
            <Button size="sm" variant="outline" onClick={() => navigate('/habits')}>
              Check in
            </Button>
          </CardContent>
        </Card>
      </div>
      {/* Smart Recommendation Engine */}
      <RecommendationsCard />
    </div>
  )
}
