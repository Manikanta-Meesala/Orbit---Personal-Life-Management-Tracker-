import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import {
  AlertTriangle,
  CalendarClock,
  GripVertical,
  Lock,
  Plus,
  Sparkles,
  Trash2,
} from 'lucide-react'
import { EmptyState, LoadingSkeleton } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { apiRequest } from '@/lib/api-client'
import { formatDurationMinutes } from '@/lib/time'
import type {
  DailySchedule,
  FixedCommitment,
  ScheduleItem,
  SchedulingStrategy,
} from '@/types/api'

const STRATEGIES: { value: SchedulingStrategy; label: string }[] = [
  { value: 'BALANCED', label: 'Balanced' },
  { value: 'DEADLINE_FOCUSED', label: 'Deadline-focused' },
  { value: 'PRIORITY_FOCUSED', label: 'Priority-focused' },
  { value: 'LEARNING_FOCUSED', label: 'Learning-focused' },
  { value: 'FITNESS_FOCUSED', label: 'Fitness-focused' },
  { value: 'CUSTOM', label: 'Custom weights' },
]

export function TimetablePage() {
  const queryClient = useQueryClient()
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10))
  const [strategy, setStrategy] = useState<SchedulingStrategy>('BALANCED')
  const [draggedId, setDraggedId] = useState<string | null>(null)

  const [fcTitle, setFcTitle] = useState('')
  const [fcStart, setFcStart] = useState('09:00')
  const [fcEnd, setFcEnd] = useState('13:00')

  const { data: schedule, isLoading } = useQuery({
    queryKey: ['daily-schedule', date],
    queryFn: () => apiRequest<DailySchedule>(`/schedules/daily?date=${date}`),
  })

  const { data: fixed = [] } = useQuery({
    queryKey: ['fixed-commitments'],
    queryFn: () => apiRequest<FixedCommitment[]>('/scheduling/fixed-commitments'),
  })

  const generateMutation = useMutation({
    mutationFn: () =>
      apiRequest<DailySchedule>('/schedules/generate', {
        method: 'POST',
        body: { date, strategy },
      }),
    onSuccess: (res) => {
      queryClient.setQueryData(['daily-schedule', date], res)
      toast.success(`Timetable generated (${res.items.length} blocks, locked items protected)`)
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Generation failed'),
  })

  const addFixed = useMutation({
    mutationFn: () =>
      apiRequest('/scheduling/fixed-commitments', {
        method: 'POST',
        body: {
          title: fcTitle.trim(),
          category: 'FIXED',
          daysOfWeek: 'MON,TUE,WED,THU,FRI,SAT,SUN',
          startTime: `${fcStart}:00`,
          endTime: `${fcEnd}:00`,
        },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['fixed-commitments'] })
      setFcTitle('')
      toast.success('Fixed commitment added')
    },
  })

  const deleteFixed = useMutation({
    mutationFn: (id: string) => apiRequest(`/scheduling/fixed-commitments/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['fixed-commitments'] }),
  })

  const swapTimes = useMutation({
    mutationFn: async ({ a, b }: { a: ScheduleItem; b: ScheduleItem }) => {
      await apiRequest(`/schedule-items/${a.id}`, {
        method: 'PUT',
        body: { startTime: b.startTime, endTime: b.endTime },
      })
      await apiRequest(`/schedule-items/${b.id}`, {
        method: 'PUT',
        body: { startTime: a.startTime, endTime: a.endTime },
      })
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['daily-schedule', date] })
      toast.success('Swapped time slots & locked edits')
    },
  })

  const handleDrop = (target: ScheduleItem) => {
    if (!draggedId || !schedule || draggedId === target.id) return
    const source = schedule.items.find((i) => i.id === draggedId)
    if (!source) return
    if (source.sourceType === 'FIXED' || target.sourceType === 'FIXED') {
      toast.error('Fixed commitments are protected and cannot be dragged.')
      return
    }
    swapTimes.mutate({ a: source, b: target })
    setDraggedId(null)
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Timetable Generator</h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Combines fixed commitments, activities, and unlocked roadmap topics without overwriting locked edits.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Input
            type="date"
            className="h-9 w-40 text-xs"
            value={date}
            onChange={(e) => setDate(e.target.value)}
          />
          <Button onClick={() => generateMutation.mutate()} disabled={generateMutation.isPending}>
            <Sparkles className="h-4 w-4" />
            Generate timetable
          </Button>
        </div>
      </div>

      {/* Strategy Selector */}
      <div className="flex flex-wrap gap-1.5">
        {STRATEGIES.map((s) => (
          <Button
            key={s.value}
            size="sm"
            variant={strategy === s.value ? 'default' : 'outline'}
            onClick={() => setStrategy(s.value)}
          >
            {s.label}
          </Button>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
        {/* Generated Timetable */}
        <div className="lg:col-span-2 space-y-3">
          {schedule?.conflicts && schedule.conflicts.length > 0 && (
            <div className="rounded-control border border-warning/40 bg-warning/10 p-3 space-y-1">
              {schedule.conflicts.map((c, i) => (
                <p key={i} className="text-xs flex items-center gap-2">
                  <AlertTriangle className="h-3.5 w-3.5 text-warning shrink-0" />
                  <span>{c.message}</span>
                </p>
              ))}
            </div>
          )}

          {isLoading ? (
            <LoadingSkeleton rows={4} />
          ) : !schedule || schedule.items.length === 0 ? (
            <EmptyState
              icon={CalendarClock}
              title="No schedule generated for this date"
              description="Choose a strategy above and click Generate timetable."
            />
          ) : (
            <div className="space-y-2">
              {schedule.items.map((item) => (
                <div
                  key={item.id}
                  draggable={item.sourceType !== 'FIXED'}
                  onDragStart={() => setDraggedId(item.id)}
                  onDragOver={(e) => e.preventDefault()}
                  onDrop={() => handleDrop(item)}
                  className="flex items-center justify-between gap-3 rounded-card border border-border bg-surface p-3.5 cursor-grab active:cursor-grabbing hover:border-primary/40 transition-colors"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <GripVertical className="h-4 w-4 text-muted-foreground shrink-0" />
                    <div className="tabular-nums text-xs font-semibold w-24 shrink-0">
                      {item.startTime.slice(0, 5)} – {item.endTime.slice(0, 5)}
                    </div>
                    <div className="min-w-0">
                      <p className="text-sm font-medium truncate flex items-center gap-1.5">
                        {item.title}
                        {item.locked && <Lock className="h-3 w-3 text-muted-foreground shrink-0" />}
                      </p>
                      <p className="text-[11px] text-muted-foreground truncate">
                        {item.reason ?? item.sourceType}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <Badge variant="muted">{formatDurationMinutes(item.plannedMinutes)}</Badge>
                    <Badge variant={item.sourceType === 'FIXED' ? 'warning' : 'default'}>
                      {item.sourceType}
                    </Badge>
                  </div>
                </div>
              ))}
            </div>
          )}

          {schedule?.overflow && schedule.overflow.length > 0 && (
            <Card>
              <CardHeader className="pb-2">
                <CardTitle className="text-xs uppercase tracking-wider text-muted-foreground">
                  Unplaced overflow ({schedule.overflow.length})
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-1.5">
                {schedule.overflow.map((o, i) => (
                  <p key={i} className="text-xs text-muted-foreground">
                    • <strong className="text-foreground">{o.title}</strong> ({o.estimatedMinutes}m) — {o.reason}
                  </p>
                ))}
              </CardContent>
            </Card>
          )}
        </div>

        {/* Fixed Commitments Sidebar */}
        <Card className="h-fit">
          <CardHeader>
            <CardTitle>Fixed Commitments</CardTitle>
            <CardDescription>Protected blocks (college, work, meals, sleep).</CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="space-y-2">
              {fixed.map((fc) => (
                <div
                  key={fc.id}
                  className="flex items-center justify-between rounded-control border border-border px-3 py-2 text-xs"
                >
                  <div className="min-w-0">
                    <p className="font-medium truncate">{fc.title}</p>
                    <p className="text-muted-foreground tabular-nums">
                      {fc.startTime.slice(0, 5)} – {fc.endTime.slice(0, 5)}
                    </p>
                  </div>
                  <Button
                    variant="ghost"
                    size="icon"
                    className="h-7 w-7 text-muted-foreground hover:text-danger"
                    onClick={() => deleteFixed.mutate(fc.id)}
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </Button>
                </div>
              ))}
            </div>

            <form
              className="space-y-2.5 pt-2 border-t border-border"
              onSubmit={(e) => {
                e.preventDefault()
                if (!fcTitle.trim()) return
                addFixed.mutate()
              }}
            >
              <div className="space-y-1">
                <Label htmlFor="fc-title">Add protected block</Label>
                <Input
                  id="fc-title"
                  placeholder="e.g., College Lectures"
                  value={fcTitle}
                  onChange={(e) => setFcTitle(e.target.value)}
                />
              </div>
              <div className="grid grid-cols-2 gap-2">
                <Input type="time" value={fcStart} onChange={(e) => setFcStart(e.target.value)} />
                <Input type="time" value={fcEnd} onChange={(e) => setFcEnd(e.target.value)} />
              </div>
              <Button type="submit" size="sm" variant="outline" className="w-full" disabled={addFixed.isPending}>
                <Plus className="h-3.5 w-3.5" />
                Add commitment
              </Button>
            </form>
          </CardContent>
        </Card>
      </div>
    </div>
  )
}

