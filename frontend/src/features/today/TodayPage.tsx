import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { toast } from 'sonner'
import {
  CalendarClock,
  CheckCircle2,
  Clock,
  Lock,
  Play,
  Plus,
  RefreshCw,
  SkipForward,
  Trash2,
  Unlock,
} from 'lucide-react'
import { EmptyState, ErrorState, LoadingSkeleton } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Modal } from '@/components/ui/modal'
import { apiRequest } from '@/lib/api-client'
import { formatDurationMinutes } from '@/lib/time'
import type {
  DailySchedule,
  RescheduleSuggestion,
  ScheduleItemStatus,
} from '@/types/api'

const STATUS_BADGE: Record<ScheduleItemStatus, 'muted' | 'default' | 'warning' | 'success' | 'danger'> = {
  PLANNED: 'danger',       // Not done yet -> Red
  IN_PROGRESS: 'default',  // Active -> Light Blue
  PARTIAL: 'danger',       // Incomplete -> Red
  COMPLETED: 'success',    // Done -> Green
  SKIPPED: 'danger',       // Not done -> Red
}

function fmtTime(t: string) {
  return t.slice(0, 5)
}

export function TodayPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10))
  const [addOpen, setAddOpen] = useState(false)
  const [reschedOpen, setReschedOpen] = useState(false)
  const [suggestions, setSuggestions] = useState<RescheduleSuggestion[]>([])

  const [title, setTitle] = useState('')
  const [startTime, setStartTime] = useState('17:00')
  const [endTime, setEndTime] = useState('18:00')
  const [notes, setNotes] = useState('')

  const { data: schedule, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['daily-schedule', date],
    queryFn: () => apiRequest<DailySchedule>(`/schedules/daily?date=${date}`),
  })

  const updateItem = useMutation({
    mutationFn: ({
      id,
      status,
      actualMinutes,
      locked,
    }: {
      id: string
      status?: ScheduleItemStatus
      actualMinutes?: number
      locked?: boolean
    }) =>
      apiRequest(`/schedule-items/${id}`, {
        method: 'PUT',
        body: { status, actualMinutes, locked },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['daily-schedule', date] })
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Update failed'),
  })

  const deleteItem = useMutation({
    mutationFn: (id: string) => apiRequest(`/schedule-items/${id}`, { method: 'DELETE' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['daily-schedule', date] })
      toast.success('Removed from today')
    },
  })

  const quickAdd = useMutation({
    mutationFn: () =>
      apiRequest(`/schedules/daily/items?date=${date}`, {
        method: 'POST',
        body: {
          title: title.trim(),
          startTime: `${startTime}:00`,
          endTime: `${endTime}:00`,
          notes: notes.trim() || null,
          locked: true,
        },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['daily-schedule', date] })
      toast.success('Added to today (roadmaps unchanged)')
      setAddOpen(false)
      setTitle('')
      setNotes('')
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Could not add item'),
  })

  const loadSuggestions = useMutation({
    mutationFn: () =>
      apiRequest<RescheduleSuggestion[]>(`/schedules/reschedule-suggestions?date=${date}`, {
        method: 'POST',
      }),
    onSuccess: (list) => {
      setSuggestions(list)
      setReschedOpen(true)
    },
  })

  const applyReschedule = useMutation({
    mutationFn: () =>
      apiRequest('/schedules/apply-reschedule', {
        method: 'POST',
        body: { suggestions },
      }),
    onSuccess: () => {
      toast.success(`Scheduled ${suggestions.length} item(s) for tomorrow`)
      setReschedOpen(false)
      setSuggestions([])
      queryClient.invalidateQueries({ queryKey: ['daily-schedule'] })
    },
  })

  if (isLoading) return <LoadingSkeleton rows={5} />
  if (isError || !schedule) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Could not load schedule.'}
        onRetry={() => void refetch()}
      />
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Today</h2>
          <p className="mt-1 text-xs text-muted-foreground tabular-nums">
            {schedule.completionPercent}% complete ·{' '}
            {formatDurationMinutes(schedule.totalActualMinutes)} actual of{' '}
            {formatDurationMinutes(schedule.totalPlannedMinutes)} planned
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Input
            type="date"
            className="h-9 w-40 text-xs"
            value={date}
            onChange={(e) => setDate(e.target.value)}
          />
          <Button
            size="sm"
            variant="outline"
            onClick={() => loadSuggestions.mutate()}
            disabled={schedule.items.length === 0 || loadSuggestions.isPending}
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Reschedule missed
          </Button>
          <Button size="sm" onClick={() => setAddOpen(true)}>
            <Plus className="h-4 w-4" />
            Quick add
          </Button>
        </div>
      </div>

      {/* Progress bar */}
      <div className="h-2 w-full rounded-full bg-surface-muted overflow-hidden">
        <div
          className="h-full rounded-full bg-primary transition-all"
          style={{ width: `${schedule.completionPercent}%` }}
        />
      </div>

      {schedule.items.length === 0 ? (
        <EmptyState
          icon={CalendarClock}
          title="No timetable items for this day"
          description="Generate a smart daily timetable from your roadmaps and commitments, or quick-add an activity."
          actionLabel="Open Timetable Generator"
          onAction={() => navigate('/timetable')}
        />
      ) : (
        <div className="space-y-2.5">
          {schedule.items.map((item) => (
            <Card key={item.id}>
              <CardContent className="p-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <div className="flex items-start gap-3 min-w-0">
                  <div className="rounded-control bg-surface-muted px-2.5 py-1.5 text-center shrink-0 tabular-nums">
                    <p className="text-xs font-semibold">{fmtTime(item.startTime)}</p>
                    <p className="text-[10px] text-muted-foreground">{fmtTime(item.endTime)}</p>
                  </div>
                  <div className="min-w-0 space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span
                        className={`text-sm font-medium ${
                          item.status === 'COMPLETED' ? 'line-through text-muted-foreground' : ''
                        }`}
                      >
                        {item.title}
                      </span>
                      <Badge variant={STATUS_BADGE[item.status]}>
                        {item.status.replace('_', ' ')}
                      </Badge>
                      <Badge variant="muted">{item.sourceType}</Badge>
                      {item.locked && <Lock className="h-3 w-3 text-muted-foreground" />}
                    </div>
                    <p className="text-xs text-muted-foreground tabular-nums">
                      <Clock className="inline h-3 w-3 mr-1" />
                      {formatDurationMinutes(item.plannedMinutes)} planned
                      {item.actualMinutes > 0 && ` · ${formatDurationMinutes(item.actualMinutes)} actual`}
                      {item.reason && ` · ${item.reason}`}
                    </p>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-1.5 shrink-0">
                  {item.status === 'PLANNED' && (
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => updateItem.mutate({ id: item.id, status: 'IN_PROGRESS' })}
                    >
                      <Play className="h-3.5 w-3.5" />
                      Start
                    </Button>
                  )}
                  {item.status !== 'COMPLETED' && (
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() =>
                        updateItem.mutate({
                          id: item.id,
                          status: 'COMPLETED',
                          actualMinutes: item.actualMinutes || item.plannedMinutes,
                        })
                      }
                    >
                      <CheckCircle2 className="h-3.5 w-3.5 text-success" />
                      Complete
                    </Button>
                  )}
                  {item.status === 'IN_PROGRESS' && (
                    <Button
                      size="sm"
                      variant="ghost"
                      onClick={() => updateItem.mutate({ id: item.id, status: 'PARTIAL' })}
                    >
                      Partial
                    </Button>
                  )}
                  {item.status === 'PLANNED' && (
                    <Button
                      size="sm"
                      variant="ghost"
                      onClick={() => updateItem.mutate({ id: item.id, status: 'SKIPPED' })}
                      aria-label="Skip"
                    >
                      <SkipForward className="h-3.5 w-3.5" />
                    </Button>
                  )}
                  <Button
                    size="icon"
                    variant="ghost"
                    className="h-8 w-8"
                    onClick={() => updateItem.mutate({ id: item.id, locked: !item.locked })}
                    aria-label={item.locked ? 'Unlock item' : 'Lock item'}
                  >
                    {item.locked ? <Lock className="h-3.5 w-3.5" /> : <Unlock className="h-3.5 w-3.5" />}
                  </Button>
                  <Button
                    size="icon"
                    variant="ghost"
                    className="h-8 w-8 text-muted-foreground hover:text-danger"
                    onClick={() => deleteItem.mutate(item.id)}
                    aria-label="Delete item"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Modal open={addOpen} title="Quick-add activity" onClose={() => setAddOpen(false)}>
        <form
          className="space-y-4"
          onSubmit={(e) => {
            e.preventDefault()
            if (!title.trim()) return
            quickAdd.mutate()
          }}
        >
          <div className="space-y-1.5">
            <Label htmlFor="qa-title">Activity</Label>
            <Input
              id="qa-title"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g., Revise SQL Joins"
              required
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <Label htmlFor="qa-start">Start time</Label>
              <Input
                id="qa-start"
                type="time"
                value={startTime}
                onChange={(e) => setStartTime(e.target.value)}
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="qa-end">End time</Label>
              <Input
                id="qa-end"
                type="time"
                value={endTime}
                onChange={(e) => setEndTime(e.target.value)}
              />
            </div>
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="qa-notes">Notes (optional)</Label>
            <Input
              id="qa-notes"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Optional note"
            />
          </div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={quickAdd.isPending}>
              Add to {date}
            </Button>
          </div>
        </form>
      </Modal>

      <Modal
        open={reschedOpen}
        title="Reschedule suggestions"
        description="ORBIT never silently moves your items. Review and approve below."
        onClose={() => setReschedOpen(false)}
      >
        {suggestions.length === 0 ? (
          <p className="text-sm text-muted-foreground">No unfinished flexible items to reschedule.</p>
        ) : (
          <div className="space-y-3">
            {suggestions.map((s) => (
              <div
                key={s.sourceItemId}
                className="rounded-control border border-border p-3 text-xs space-y-1"
              >
                <p className="font-medium text-foreground">{s.title}</p>
                <p className="text-muted-foreground tabular-nums">
                  {s.suggestedDate} · {fmtTime(s.suggestedStartTime)}–{fmtTime(s.suggestedEndTime)} ({s.durationMinutes}m)
                </p>
              </div>
            ))}
            <div className="flex justify-end gap-2 pt-2">
              <Button variant="outline" size="sm" onClick={() => setReschedOpen(false)}>
                Cancel
              </Button>
              <Button size="sm" onClick={() => applyReschedule.mutate()} disabled={applyReschedule.isPending}>
                Apply suggestions
              </Button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  )
}

