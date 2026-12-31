import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { CheckCircle2, Circle, Plus, Target, Trash2 } from 'lucide-react'
import { EmptyState, ErrorState, LoadingSkeleton } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { ConfirmDialog, Modal } from '@/components/ui/modal'
import { apiRequest } from '@/lib/api-client'
import type { Goal, GoalHorizon, LifeArea, PriorityLevel } from '@/types/api'

const HORIZONS: { value: '' | GoalHorizon; label: string }[] = [
  { value: '', label: 'All' },
  { value: 'DAILY', label: 'Daily' },
  { value: 'WEEKLY', label: 'Weekly' },
  { value: 'MONTHLY', label: 'Monthly' },
  { value: 'YEARLY', label: 'Yearly' },
  { value: 'LONG_TERM', label: 'Long-term' },
]

const ASSESSMENT_BADGE: Record<string, 'success' | 'warning' | 'danger' | 'muted'> = {
  COMPLETED: 'success',    // Green
  ON_TRACK: 'success',     // Green
  AT_RISK: 'danger',       // Red deadline warning
  OVERDUE: 'danger',       // Red overdue deadline
  NO_DEADLINE: 'muted',
}

export function GoalsPage() {
  const queryClient = useQueryClient()
  const [horizonFilter, setHorizonFilter] = useState<'' | GoalHorizon>('')
  const [modalOpen, setModalOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<Goal | null>(null)
  const [milestoneDraft, setMilestoneDraft] = useState<Record<string, string>>({})

  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [lifeAreaId, setLifeAreaId] = useState('')
  const [horizon, setHorizon] = useState<GoalHorizon>('MONTHLY')
  const [priority, setPriority] = useState<PriorityLevel>('MEDIUM')
  const [targetDate, setTargetDate] = useState('')
  const [targetValue, setTargetValue] = useState('')
  const [targetUnit, setTargetUnit] = useState('')

  const { data: areas = [] } = useQuery({
    queryKey: ['life-areas'],
    queryFn: () => apiRequest<LifeArea[]>('/life-areas'),
  })

  const { data: goals = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ['goals', horizonFilter],
    queryFn: () => apiRequest<Goal[]>(horizonFilter ? `/goals?horizon=${horizonFilter}` : '/goals'),
  })

  const createGoal = useMutation({
    mutationFn: () =>
      apiRequest<Goal>('/goals', {
        method: 'POST',
        body: {
          title: title.trim(),
          description: description.trim() || null,
          lifeAreaId: lifeAreaId || null,
          horizon,
          priority,
          status: 'ACTIVE',
          targetDate: targetDate || null,
          targetValue: targetValue ? Number(targetValue) : null,
          targetUnit: targetUnit.trim() || null,
        },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['goals'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      toast.success('Goal created')
      setModalOpen(false)
      setTitle('')
      setDescription('')
      setTargetDate('')
      setTargetValue('')
      setTargetUnit('')
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Failed to create goal'),
  })

  const deleteGoal = useMutation({
    mutationFn: (id: string) => apiRequest<void>(`/goals/${id}`, { method: 'DELETE' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['goals'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      toast.success('Goal deleted')
      setDeleteTarget(null)
    },
  })

  const addMilestone = useMutation({
    mutationFn: ({ goalId, mTitle }: { goalId: string; mTitle: string }) =>
      apiRequest(`/goals/${goalId}/milestones`, {
        method: 'POST',
        body: { title: mTitle, completed: false },
      }),
    onSuccess: (_, vars) => {
      queryClient.invalidateQueries({ queryKey: ['goals'] })
      setMilestoneDraft((prev) => ({ ...prev, [vars.goalId]: '' }))
    },
  })

  const toggleMilestone = useMutation({
    mutationFn: ({
      goalId,
      milestoneId,
      mTitle,
      completed,
    }: {
      goalId: string
      milestoneId: string
      mTitle: string
      completed: boolean
    }) =>
      apiRequest(`/goals/${goalId}/milestones/${milestoneId}`, {
        method: 'PUT',
        body: { title: mTitle, completed: !completed },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['goals'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
    },
  })

  const areaMap = new Map(areas.map((a) => [a.id, a]))

  if (isLoading) return <LoadingSkeleton rows={4} />
  if (isError) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Could not load goals.'}
        onRetry={() => void refetch()}
      />
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">My Goals</h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Track short-term and long-term goals with milestones and pace-based deadline predictions.
          </p>
        </div>
        <Button size="sm" onClick={() => setModalOpen(true)}>
          <Plus className="h-4 w-4" />
          New goal
        </Button>
      </div>

      {/* Horizon filter */}
      <div className="flex flex-wrap gap-1.5">
        {HORIZONS.map((h) => (
          <Button
            key={h.label}
            size="sm"
            variant={horizonFilter === h.value ? 'default' : 'outline'}
            onClick={() => setHorizonFilter(h.value)}
          >
            {h.label}
          </Button>
        ))}
      </div>

      {goals.length === 0 ? (
        <EmptyState
          icon={Target}
          title="No goals yet"
          description="Set a measurable goal and break it down into milestones to see pace predictions."
          actionLabel="Create first goal"
          onAction={() => setModalOpen(true)}
        />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {goals.map((goal) => {
            const area = goal.lifeAreaId ? areaMap.get(goal.lifeAreaId) : undefined
            const assessment = goal.prediction?.assessment ?? 'NO_DEADLINE'
            return (
              <Card key={goal.id}>
                <CardHeader className="pb-3">
                  <div className="flex items-start justify-between gap-2">
                    <div className="space-y-1 min-w-0">
                      <div className="flex flex-wrap items-center gap-2">
                        <CardTitle className="text-base">{goal.title}</CardTitle>
                        <Badge variant="muted">{goal.horizon.replace('_', ' ')}</Badge>
                        <Badge variant={ASSESSMENT_BADGE[assessment] ?? 'muted'}>
                          {assessment.replace('_', ' ')}
                        </Badge>
                      </div>
                      <CardDescription>
                        {area ? `${area.name} · ` : ''}
                        {goal.targetDate ? `Target ${goal.targetDate}` : 'No target date'}
                      </CardDescription>
                    </div>
                    <Button
                      variant="ghost"
                      size="icon"
                      className="h-7 w-7 text-muted-foreground hover:text-danger shrink-0"
                      onClick={() => setDeleteTarget(goal)}
                      aria-label="Delete goal"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </Button>
                  </div>
                </CardHeader>

                <CardContent className="space-y-3">
                  {/* Progress bar */}
                  <div className="space-y-1">
                    <div className="flex items-center justify-between text-xs tabular-nums">
                      <span className="text-muted-foreground">Progress</span>
                      <span className="font-semibold">{goal.progressPercent}%</span>
                    </div>
                    <div className="h-2 w-full rounded-full bg-surface-muted overflow-hidden">
                      <div
                        className="h-full rounded-full bg-primary transition-all"
                        style={{ width: `${goal.progressPercent}%` }}
                      />
                    </div>
                    {goal.prediction?.message && (
                      <p className="text-[11px] text-muted-foreground">{goal.prediction.message}</p>
                    )}
                  </div>

                  {/* Milestones */}
                  <div className="space-y-1.5 pt-2 border-t border-border/60">
                    <p className="text-[11px] font-medium uppercase tracking-wider text-muted-foreground">
                      Milestones ({goal.milestones.filter((m) => m.completed).length}/
                      {goal.milestones.length})
                    </p>
                    {goal.milestones.map((m) => (
                      <button
                        key={m.id}
                        type="button"
                        onClick={() =>
                          toggleMilestone.mutate({
                            goalId: goal.id,
                            milestoneId: m.id,
                            mTitle: m.title,
                            completed: m.completed,
                          })
                        }
                        className="flex w-full items-center gap-2 rounded-control px-2 py-1.5 text-left text-xs hover:bg-surface-muted transition-colors"
                      >
                        {m.completed ? (
                          <CheckCircle2 className="h-4 w-4 text-success shrink-0" />
                        ) : (
                          <Circle className="h-4 w-4 text-muted-foreground shrink-0" />
                        )}
                        <span className={m.completed ? 'line-through text-muted-foreground' : ''}>
                          {m.title}
                        </span>
                      </button>
                    ))}
                    <form
                      className="flex gap-2 pt-1"
                      onSubmit={(e) => {
                        e.preventDefault()
                        const draft = (milestoneDraft[goal.id] ?? '').trim()
                        if (!draft) return
                        addMilestone.mutate({ goalId: goal.id, mTitle: draft })
                      }}
                    >
                      <Input
                        placeholder="Add milestone..."
                        className="h-8 text-xs"
                        value={milestoneDraft[goal.id] ?? ''}
                        onChange={(e) =>
                          setMilestoneDraft((prev) => ({ ...prev, [goal.id]: e.target.value }))
                        }
                      />
                      <Button type="submit" size="sm" variant="outline" className="h-8">
                        Add
                      </Button>
                    </form>
                  </div>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}

      <Modal open={modalOpen} title="Create goal" onClose={() => setModalOpen(false)}>
        <form
          className="space-y-4"
          onSubmit={(e) => {
            e.preventDefault()
            if (!title.trim()) return
            createGoal.mutate()
          }}
        >
          <div className="space-y-1.5">
            <Label htmlFor="goal-title">Goal title</Label>
            <Input
              id="goal-title"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g., Complete GATE DBMS syllabus"
              required
            />
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="goal-desc">Description</Label>
            <Input
              id="goal-desc"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Optional details"
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <Label htmlFor="goal-area">Life area</Label>
              <select
                id="goal-area"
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
              <Label htmlFor="goal-horizon">Horizon</Label>
              <select
                id="goal-horizon"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                value={horizon}
                onChange={(e) => setHorizon(e.target.value as GoalHorizon)}
              >
                <option value="DAILY">Daily</option>
                <option value="WEEKLY">Weekly</option>
                <option value="MONTHLY">Monthly</option>
                <option value="YEARLY">Yearly</option>
                <option value="LONG_TERM">Long-term</option>
              </select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-priority">Priority</Label>
              <select
                id="goal-priority"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                value={priority}
                onChange={(e) => setPriority(e.target.value as PriorityLevel)}
              >
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
                <option value="CRITICAL">Critical</option>
              </select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-target-date">Target date</Label>
              <Input
                id="goal-target-date"
                type="date"
                value={targetDate}
                onChange={(e) => setTargetDate(e.target.value)}
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-target-val">Measurable target (optional)</Label>
              <Input
                id="goal-target-val"
                type="number"
                value={targetValue}
                onChange={(e) => setTargetValue(e.target.value)}
                placeholder="e.g., 100"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-unit">Unit (optional)</Label>
              <Input
                id="goal-unit"
                value={targetUnit}
                onChange={(e) => setTargetUnit(e.target.value)}
                placeholder="e.g., problems, hours"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={createGoal.isPending}>
              Create goal
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete goal?"
        message={`Delete "${deleteTarget?.title}" and its milestones?`}
        onConfirm={() => deleteTarget && deleteGoal.mutate(deleteTarget.id)}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  )
}

