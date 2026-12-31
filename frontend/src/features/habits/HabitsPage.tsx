import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { Check, CheckSquare, Flame, Plus, Coffee, SkipForward, Trash2 } from 'lucide-react'
import { EmptyState, ErrorState, LoadingSkeleton } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { ConfirmDialog, Modal } from '@/components/ui/modal'
import { apiRequest } from '@/lib/api-client'
import type { Habit, HabitFrequency, HabitLogStatus, HabitType, LifeArea } from '@/types/api'

export function HabitsPage() {
  const queryClient = useQueryClient()
  const [modalOpen, setModalOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<Habit | null>(null)
  const todayStr = new Date().toISOString().slice(0, 10)

  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [lifeAreaId, setLifeAreaId] = useState('')
  const [habitType, setHabitType] = useState<HabitType>('YES_NO')
  const [frequency, setFrequency] = useState<HabitFrequency>('DAILY')
  const [targetValue, setTargetValue] = useState(1)
  const [targetUnit, setTargetUnit] = useState('')
  const [restDays, setRestDays] = useState('')

  const { data: areas = [] } = useQuery({
    queryKey: ['life-areas'],
    queryFn: () => apiRequest<LifeArea[]>('/life-areas'),
  })

  const { data: habits = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ['habits'],
    queryFn: () => apiRequest<Habit[]>(`/habits?date=${todayStr}`),
  })

  const createHabit = useMutation({
    mutationFn: () =>
      apiRequest<Habit>('/habits', {
        method: 'POST',
        body: {
          name: name.trim(),
          description: description.trim() || null,
          lifeAreaId: lifeAreaId || null,
          habitType,
          frequency,
          targetValue,
          targetUnit: targetUnit.trim() || null,
          restDays: restDays.trim() || null,
          startDate: todayStr,
        },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['habits'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      queryClient.invalidateQueries({ queryKey: ['life-areas'] })
      toast.success('Habit created')
      setModalOpen(false)
      setName('')
      setDescription('')
      setTargetUnit('')
      setRestDays('')
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Failed to create habit'),
  })

  const logHabit = useMutation({
    mutationFn: ({ id, status, value }: { id: string; status: HabitLogStatus; value?: number }) =>
      apiRequest(`/habits/${id}/logs`, {
        method: 'POST',
        body: { logDate: todayStr, status, value },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['habits'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Failed to log habit'),
  })

  const deleteHabit = useMutation({
    mutationFn: (id: string) => apiRequest<void>(`/habits/${id}`, { method: 'DELETE' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['habits'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      queryClient.invalidateQueries({ queryKey: ['life-areas'] })
      toast.success('Habit deleted')
      setDeleteTarget(null)
    },
  })

  const areaMap = new Map(areas.map((a) => [a.id, a]))

  if (isLoading) return <LoadingSkeleton rows={4} />
  if (isError) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Could not load habits.'}
        onRetry={() => void refetch()}
      />
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Habits</h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Build consistency gently. Skipped and rest days preserve streaks without penalty.
          </p>
        </div>
        <Button size="sm" onClick={() => setModalOpen(true)}>
          <Plus className="h-4 w-4" />
          New habit
        </Button>
      </div>

      {habits.length === 0 ? (
        <EmptyState
          icon={CheckSquare}
          title="No habits tracked yet"
          description="Add yes/no, numerical, duration, or weekly-target habits with optional rest days."
          actionLabel="Create first habit"
          onAction={() => setModalOpen(true)}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {habits.map((h) => {
            const area = h.lifeAreaId ? areaMap.get(h.lifeAreaId) : undefined
            const todayStatus = h.todayLog?.status
            return (
              <Card key={h.id}>
                <CardHeader className="pb-2">
                  <div className="flex items-start justify-between gap-2">
                    <div className="space-y-1 min-w-0">
                      <div className="flex flex-wrap items-center gap-2">
                        <CardTitle className="text-base">{h.name}</CardTitle>
                        {todayStatus && (
                          <Badge
                            variant={
                              todayStatus === 'COMPLETED'
                                ? 'success'
                                : todayStatus === 'REST' || todayStatus === 'SKIPPED'
                                  ? 'muted'
                                  : 'warning'
                            }
                          >
                            {todayStatus}
                          </Badge>
                        )}
                      </div>
                      <CardDescription>
                        {area ? `${area.name} · ` : ''}
                        {h.habitType === 'YES_NO'
                          ? h.frequency
                          : `Target: ${h.targetValue} ${h.targetUnit ?? ''}`}
                      </CardDescription>
                    </div>
                    <Button
                      variant="ghost"
                      size="icon"
                      className="h-7 w-7 text-muted-foreground hover:text-danger shrink-0"
                      onClick={() => setDeleteTarget(h)}
                      aria-label="Delete habit"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </Button>
                  </div>
                </CardHeader>

                <CardContent className="space-y-4">
                  <div className="flex items-center gap-4 text-xs tabular-nums">
                    <span className="inline-flex items-center gap-1 font-medium text-foreground">
                      <Flame className="h-3.5 w-3.5 text-warning" />
                      {h.currentStreak}d streak
                    </span>
                    <span className="text-muted-foreground">Best: {h.longestStreak}d</span>
                    <span className="text-muted-foreground">
                      30d consistency: {h.consistency30DayPct}%
                    </span>
                  </div>

                  <div className="flex flex-wrap gap-2">
                    <Button
                      size="sm"
                      variant={todayStatus === 'COMPLETED' ? 'default' : 'outline'}
                      onClick={() =>
                        logHabit.mutate({
                          id: h.id,
                          status: 'COMPLETED',
                          value: h.targetValue,
                        })
                      }
                    >
                      <Check className="h-3.5 w-3.5" />
                      Done
                    </Button>
                    <Button
                      size="sm"
                      variant={todayStatus === 'SKIPPED' ? 'secondary' : 'ghost'}
                      onClick={() => logHabit.mutate({ id: h.id, status: 'SKIPPED', value: 0 })}
                    >
                      <SkipForward className="h-3.5 w-3.5" />
                      Skip
                    </Button>
                    <Button
                      size="sm"
                      variant={todayStatus === 'REST' ? 'secondary' : 'ghost'}
                      onClick={() => logHabit.mutate({ id: h.id, status: 'REST', value: 0 })}
                    >
                      <Coffee className="h-3.5 w-3.5" />
                      Rest day
                    </Button>
                  </div>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}

      <Modal open={modalOpen} title="Create habit" onClose={() => setModalOpen(false)}>
        <form
          className="space-y-4"
          onSubmit={(e) => {
            e.preventDefault()
            if (!name.trim()) return
            createHabit.mutate()
          }}
        >
          <div className="space-y-1.5">
            <Label htmlFor="habit-name">Habit name</Label>
            <Input
              id="habit-name"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g., Drink 3L water"
              required
            />
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="habit-desc">Description</Label>
            <Input
              id="habit-desc"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Optional note"
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <Label htmlFor="habit-area">Life area</Label>
              <select
                id="habit-area"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                value={lifeAreaId}
                onChange={(e) => setLifeAreaId(e.target.value)}
              >
                <option value="">None</option>
                {areas.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="habit-type">Type</Label>
              <select
                id="habit-type"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                value={habitType}
                onChange={(e) => setHabitType(e.target.value as HabitType)}
              >
                <option value="YES_NO">Yes / No</option>
                <option value="NUMERICAL">Numerical</option>
                <option value="DURATION">Duration</option>
                <option value="WEEKLY_TARGET">Weekly target</option>
              </select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="habit-freq">Frequency</Label>
              <select
                id="habit-freq"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                value={frequency}
                onChange={(e) => setFrequency(e.target.value as HabitFrequency)}
              >
                <option value="DAILY">Daily</option>
                <option value="WEEKLY">Weekly</option>
                <option value="CUSTOM">Custom</option>
              </select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="habit-rest">Rest days (optional)</Label>
              <Input
                id="habit-rest"
                value={restDays}
                onChange={(e) => setRestDays(e.target.value)}
                placeholder="e.g., SUNDAY"
              />
            </div>
            {habitType !== 'YES_NO' && (
              <>
                <div className="space-y-1.5">
                  <Label htmlFor="habit-target">Target value</Label>
                  <Input
                    id="habit-target"
                    type="number"
                    min={1}
                    value={targetValue}
                    onChange={(e) => setTargetValue(Number(e.target.value))}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="habit-unit">Unit</Label>
                  <Input
                    id="habit-unit"
                    value={targetUnit}
                    onChange={(e) => setTargetUnit(e.target.value)}
                    placeholder="e.g., min, pages, liters"
                  />
                </div>
              </>
            )}
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={createHabit.isPending}>
              Create habit
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete habit?"
        message={`Delete "${deleteTarget?.name}" and its log history?`}
        onConfirm={() => deleteTarget && deleteHabit.mutate(deleteTarget.id)}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  )
}

