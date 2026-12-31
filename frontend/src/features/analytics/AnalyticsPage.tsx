import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { toast } from 'sonner'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { BarChart3, Download } from 'lucide-react'
import { ErrorState, LoadingSkeleton } from '@/components/shared/states'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { apiRequest, getAccessToken } from '@/lib/api-client'
import { formatDurationMinutes } from '@/lib/time'

interface DailyPoint {
  date: string
  plannedActivities: number
  completedActivities: number
  plannedMinutes: number
  actualMinutes: number
  workoutMinutes: number
  sleepHours: number | null
  habitsCompleted: number
  habitsTotal: number
}

interface PeriodReport {
  periodType: string
  fromDate: string
  toDate: string
  totalPlannedActivities: number
  totalCompletedActivities: number
  totalPlannedMinutes: number
  totalActualMinutes: number
  totalWorkoutMinutes: number
  averageSleepHours: number | null
  activeGoals: number
  completedGoals: number
  activeRoadmaps: number
  dailySeries: DailyPoint[]
}

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string | undefined) || '/api/v1'

export function AnalyticsPage() {
  const [mode, setMode] = useState<'weekly' | 'monthly'>('weekly')
  const today = new Date().toISOString().slice(0, 10)
  const monthKey = today.slice(0, 7)

  const { data: report, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['analytics', mode, monthKey],
    queryFn: () =>
      apiRequest<PeriodReport>(
        mode === 'weekly' ? '/analytics/weekly' : `/analytics/monthly?month=${monthKey}`,
      ),
  })

  const downloadCsv = async () => {
    if (!report) return
    try {
      const token = getAccessToken()
      const res = await fetch(
        `${API_BASE_URL}/analytics/export?format=csv&from=${report.fromDate}&to=${report.toDate}`,
        {
          credentials: 'include',
          headers: token ? { Authorization: `Bearer ${token}` } : {},
        },
      )
      if (!res.ok) throw new Error('Export failed')
      const blob = await res.blob()
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `orbit-report-${report.fromDate}-to-${report.toDate}.csv`
      a.click()
      URL.revokeObjectURL(url)
      toast.success('CSV report downloaded')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not export CSV')
    }
  }

  if (isLoading) return <LoadingSkeleton rows={4} />
  if (isError || !report) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Could not load analytics.'}
        onRetry={() => void refetch()}
      />
    )
  }

  const chartData = report.dailySeries.map((d) => ({
    ...d,
    label: d.date.slice(5),
  }))

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Progress &amp; Analytics</h2>
          <p className="mt-1 text-xs text-muted-foreground tabular-nums">
            {report.fromDate} → {report.toDate} · Real database metrics only (zero fabricated data)
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <div className="neu-inset inline-flex rounded-full p-1 gap-1">
            <Button size="sm" variant={mode === 'weekly' ? 'outline' : 'ghost'} onClick={() => setMode('weekly')}>
              Weekly
            </Button>
            <Button size="sm" variant={mode === 'monthly' ? 'outline' : 'ghost'} onClick={() => setMode('monthly')}>
              Monthly
            </Button>
          </div>
          <Button size="sm" variant="outline" onClick={() => void downloadCsv()}>
            <Download className="h-3.5 w-3.5" />
            Export CSV
          </Button>
        </div>
      </div>

      {/* Summary KPIs */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-4">
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Activities Completed</CardDescription>
            <CardTitle className="text-2xl tabular-nums">
              {report.totalCompletedActivities}
              <span className="text-sm font-normal text-muted-foreground">
                /{report.totalPlannedActivities}
              </span>
            </CardTitle>
          </CardHeader>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Actual vs Planned</CardDescription>
            <CardTitle className="text-2xl tabular-nums">
              {formatDurationMinutes(report.totalActualMinutes)}
            </CardTitle>
          </CardHeader>
          <CardContent className="text-xs text-muted-foreground tabular-nums">
            of {formatDurationMinutes(report.totalPlannedMinutes)} planned
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Workout Time</CardDescription>
            <CardTitle className="text-2xl tabular-nums">
              {formatDurationMinutes(report.totalWorkoutMinutes)}
            </CardTitle>
          </CardHeader>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Avg Sleep</CardDescription>
            <CardTitle className="text-2xl tabular-nums">
              {report.averageSleepHours != null ? `${report.averageSleepHours}h` : '—'}
            </CardTitle>
          </CardHeader>
        </Card>
      </div>

      {/* Planned vs Actual Bar Chart */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <BarChart3 className="h-4 w-4 text-primary" />
            Planned vs Actual Minutes
          </CardTitle>
        </CardHeader>
        <CardContent className="h-72">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
              <XAxis dataKey="label" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} />
              <Tooltip />
              <Bar dataKey="plannedMinutes" name="Planned (min)" fill="#7DD3FC" radius={[4, 4, 0, 0]} />
              <Bar dataKey="actualMinutes" name="Actual (min)" fill="#16A34A" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </CardContent>
      </Card>

      {/* Workout & Sleep Trend */}
      <Card>
        <CardHeader>
          <CardTitle>Sleep &amp; Workout Trend</CardTitle>
        </CardHeader>
        <CardContent className="h-64">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
              <XAxis dataKey="label" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} />
              <Tooltip />
              <Line type="monotone" dataKey="sleepHours" name="Sleep (hrs)" stroke="#16A34A" strokeWidth={2} connectNulls />
              <Line type="monotone" dataKey="workoutMinutes" name="Workout (min)" stroke="#0EA5E9" strokeWidth={2} />
            </LineChart>
          </ResponsiveContainer>
        </CardContent>
      </Card>
    </div>
  )
}

