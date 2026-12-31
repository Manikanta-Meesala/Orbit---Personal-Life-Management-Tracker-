import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { apiRequest } from '@/lib/api-client'
import { formatDurationMinutes } from '@/lib/time'
import type { DailySchedule } from '@/types/api'

function startOfWeekIso(dateStr: string): string {
  const d = new Date(`${dateStr}T00:00:00`)
  const day = d.getDay()
  const diff = (day === 0 ? -6 : 1) - day
  d.setDate(d.getDate() + diff)
  return d.toISOString().slice(0, 10)
}

function addDays(dateStr: string, days: number): string {
  const d = new Date(`${dateStr}T00:00:00`)
  d.setDate(d.getDate() + days)
  return d.toISOString().slice(0, 10)
}

export function CalendarPage() {
  const [view, setView] = useState<'week' | 'month'>('week')
  const [anchorDate, setAnchorDate] = useState(() => new Date().toISOString().slice(0, 10))
  const weekStart = startOfWeekIso(anchorDate)
  const monthKey = anchorDate.slice(0, 7)

  const { data: weekData = [] } = useQuery({
    queryKey: ['weekly-schedule', weekStart],
    queryFn: () => apiRequest<DailySchedule[]>(`/schedules/weekly?start=${weekStart}`),
    enabled: view === 'week',
  })

  const { data: monthData = [] } = useQuery({
    queryKey: ['monthly-schedule', monthKey],
    queryFn: () => apiRequest<DailySchedule[]>(`/schedules/monthly?month=${monthKey}`),
    enabled: view === 'month',
  })

  const shift = (delta: number) => {
    setAnchorDate((prev) => addDays(prev, view === 'week' ? delta * 7 : delta * 30))
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Calendar</h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Weekly and monthly overview of your real scheduled blocks.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button size="sm" variant={view === 'week' ? 'default' : 'outline'} onClick={() => setView('week')}>
            Week
          </Button>
          <Button size="sm" variant={view === 'month' ? 'default' : 'outline'} onClick={() => setView('month')}>
            Month
          </Button>
          <Button size="icon" variant="outline" className="h-8 w-8" onClick={() => shift(-1)}>
            <ChevronLeft className="h-4 w-4" />
          </Button>
          <Button size="icon" variant="outline" className="h-8 w-8" onClick={() => shift(1)}>
            <ChevronRight className="h-4 w-4" />
          </Button>
        </div>
      </div>

      {view === 'week' ? (
        <div className="grid grid-cols-1 md:grid-cols-7 gap-3">
          {weekData.map((day) => (
            <Card key={day.scheduleDate} className="min-h-[160px]">
              <CardHeader className="p-3 pb-2">
                <CardTitle className="text-xs font-semibold tabular-nums flex items-center justify-between">
                  <span>{day.scheduleDate.slice(5)}</span>
                  <span className="text-muted-foreground font-normal">
                    {day.items.length > 0 ? formatDurationMinutes(day.totalPlannedMinutes) : ''}
                  </span>
                </CardTitle>
              </CardHeader>
              <CardContent className="p-3 pt-0 space-y-1.5">
                {day.items.length === 0 ? (
                  <p className="text-[11px] text-muted-foreground">—</p>
                ) : (
                  day.items.map((item) => (
                    <div
                      key={item.id}
                      className="rounded border border-border bg-surface-muted px-2 py-1 text-[11px]"
                    >
                      <p className="font-medium truncate">{item.title}</p>
                      <p className="text-muted-foreground tabular-nums">
                        {item.startTime.slice(0, 5)}–{item.endTime.slice(0, 5)}
                      </p>
                    </div>
                  ))
                )}
              </CardContent>
            </Card>
          ))}
        </div>
      ) : (
        <Card>
          <CardHeader>
            <CardTitle className="tabular-nums">{monthKey}</CardTitle>
          </CardHeader>
          <CardContent className="space-y-2">
            {monthData.length === 0 ? (
              <p className="text-xs text-muted-foreground">No schedules recorded for {monthKey} yet.</p>
            ) : (
              monthData.map((d) => (
                <div
                  key={d.scheduleDate}
                  className="flex items-center justify-between rounded-control border border-border px-3 py-2 text-xs"
                >
                  <span className="font-medium tabular-nums">{d.scheduleDate}</span>
                  <div className="flex items-center gap-2">
                    <Badge variant="muted">{d.strategy}</Badge>
                    <span className="tabular-nums text-muted-foreground">
                      {d.items.length} blocks · {formatDurationMinutes(d.totalPlannedMinutes)}
                    </span>
                    <Badge variant={d.completionPercent >= 80 ? 'success' : 'default'}>
                      {d.completionPercent}%
                    </Badge>
                  </div>
                </div>
              ))
            )}
          </CardContent>
        </Card>
      )}
    </div>
  )
}

