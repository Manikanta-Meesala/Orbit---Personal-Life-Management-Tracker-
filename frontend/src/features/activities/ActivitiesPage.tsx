import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { Activity as ActivityIcon, CheckCircle2, Clock, Plus, SkipForward, Trash2 } from 'lucide-react'
import { EmptyState, ErrorState, LoadingSkeleton } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { ConfirmDialog, Modal } from '@/components/ui/modal'
import { apiRequest } from '@/lib/api-client'
import { formatDurationMinutes } from '@/lib/time'
import type {
  Activity,
  ActivityStatus,
  Goal,
  LifeArea,
  PageResponse,
  PriorityLevel,
  TrackingType,
} from '@/types/api'

const TRACKING_TYPES: { value: TrackingType; label: string }[] = [
  { value: 'SIMPLE', label: 'Simple completion' },
  { value: 'DURATION', label: 'Duration-based' },
  { value: 'COUNT', label: 'Count-based' },
  { value: 'REPETITION', label: 'Repetition-based' },
  { value: 'WEIGHT_MEASUREMENT', label: 'Weight & measurement' },
  { value: 'TOPIC_PROGRESS', label: 'Topic progress' },
  { value: 'CUSTOM', label: 'Custom tracking' },
]

const STATUS_BADGE: Record<ActivityStatus, 'muted' | 'default' | 'warning' | 'success' | 'danger'> = {
  PENDING: 'danger',       // Not done -> Red
  IN_PROGRESS: 'default',  // Active -> Light Blue
  PARTIAL: 'danger',       // Incomplete -> Red
  COMPLETED: 'success',    // Done -> Green
  SKIPPED: 'danger',       // Not done -> Red
}

export function ActivitiesPage() {
  const queryClient = useQueryClient()
  const [statusFilter, setStatusFilter] = useState<string>('')
  const [modalOpen, setModalOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<Activity | null>(null)

  const todayStr = new Date().toISOString().slice(0, 10)
  const [name, setName] = useState('')
  const [lifeAreaId, setLifeAreaId] = useState('')
  const [goalId, setGoalId] = useState('')
  const [scheduledDate, setScheduledDate] = useState(todayStr)
  const [estimatedMinutes, setEstimatedMinutes] = useState(45)
  const [priority, setPriority] = useState<PriorityLevel>('MEDIUM')
  const [trackingType, setTrackingType] = useState<TrackingType>('SIMPLE')
  const [targetValue, setTargetValue] = useState('')
  const [targetUnit, setTargetUnit] = useState('')

  const { data: areas = [] } = useQuery({
    queryKey: ['life-areas'],
    queryFn: () => apiRequest<LifeArea[]>('/life-areas'),
  })

  const { data: goals = [] } = useQuery({
    queryKey: ['goals', ''],
    queryFn: () => apiRequest<Goal[]>('/goals'),
  })

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['activities', statusFilter],
    queryFn: () =>
      apiRequest<PageResponse<Activity>>(
        statusFilter ? `/activities?status=${statusFilter}&size=50` : '/activities?size=50',
      ),
  })

  const createActivity = useMutation({
    mutationFn: () =>
      apiRequest<Activity>('/activities', {
        method: 'POST',
        body: {
          name: name.trim(),
          lifeAreaId: lifeAreaId || null,
          goalId: goalId || null,
          scheduledDate: scheduledDate || null,
          estimatedMinutes,
          priority,
          trackingType,
          targetValue: targetValue ? Number(targetValue) : null,
          targetUnit: targetUnit.trim() || null,
        },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['activities'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      queryClient.invalidateQueries({ queryKey: ['life-areas'] })
      toast.success('Activity created')
      setModalOpen(false)
      setName('')
      setTargetValue('')
      setTargetUnit('')
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Failed to create activity'),
  })

  const updateStatus = useMutation({
    mutationFn: ({
      id,
      status,
      actualMinutes,
    }: {
      id: string
      status: ActivityStatus
      actualMinutes?: number
    }) =>
      apiRequest<Activity>(`/activities/${id}/status`, {
        method: 'PATCH',
        body: { status, actualMinutes },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['activities'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      queryClient.invalidateQueries({ queryKey: ['life-areas'] })
    },
  })

  const deleteActivity = useMutation({
    mutationFn: (id: string) => apiRequest<void>(`/activities/${id}`, { method: 'DELETE' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['activities'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      queryClient.invalidateQueries({ queryKey: ['life-areas'] })
      toast.success('Activity deleted')
      setDeleteTarget(null)
    },
  })

  const areaMap = new Map(areas.map((a) => [a.id, a]))
  const items = data?.items ?? []

  if (isLoading) return <LoadingSkeleton rows={5} />
  if (isError) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Could not load activities.'}
        onRetry={() => void refetch()}
      />
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">All Activities</h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Unified tasks across every life area. Activities are only completed by your explicit action.
          </p>
        </div>
        <Button size="sm" onClick={() => setModalOpen(true)}>
          <Plus className="h-4 w-4" />
          New activity
        </Button>
      </div>

      {/* Status filters */}
      <div className="flex flex-wrap gap-1.5">
        {['', 'PENDING', 'IN_PROGRESS', 'PARTIAL', 'COMPLETED', 'SKIPPED'].map((st) => (
          <Button
            key={st || 'ALL'}
            size="sm"
            variant={statusFilter === st ? 'default' : 'outline'}
            onClick={() => setStatusFilter(st)}
          >
            {st ? st.replace('_', ' ') : 'All'}
          </Button>
        ))}
      </div>

      {items.length === 0 ? (
        <EmptyState
          icon={ActivityIcon}
          title="No activities yet"
          description="Create study sessions, workouts, reading, meditation, or personal tasks across any life area."
          actionLabel="Add first activity"
          onAction={() => setModalOpen(true)}
        />
      ) : (
        <div className="space-y-2.5">
          {items.map((act) => {
            const area = act.lifeAreaId ? areaMap.get(act.lifeAreaId) : undefined
            return (
              <Card key={act.id}>
                <CardContent className="p-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                  <div className="space-y-1 min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      {area && (
                        <span
                          className="h-2.5 w-2.5 rounded-full shrink-0"
                          style={{ backgroundColor: area.color }}
                        />
                      )}
                      <span
                        className={`text-sm font-medium ${
                          act.status === 'COMPLETED' ? 'line-through text-muted-foreground' : ''
                        }`}
                      >
                        {act.name}
                      </span>
                      <Badge variant={STATUS_BADGE[act.status]}>
                        {act.status.replace('_', ' ')}
                      </Badge>
                      <Badge variant="muted">{act.trackingType.replace('_', ' ')}</Badge>
                    </div>
                    <div className="flex flex-wrap items-center gap-3 text-xs text-muted-foreground tabular-nums">
                      {area && <span>{area.name}</span>}
                      {act.scheduledDate && <span>{act.scheduledDate}</span>}
                      <span className="inline-flex items-center gap-1">
                        <Clock className="h-3 w-3" />
                        {formatDurationMinutes(act.estimatedMinutes)} est.
                        {act.actualMinutes > 0 && ` / ${formatDurationMinutes(act.actualMinutes)} actual`}
                      </span>
                      {act.targetValue != null && (
                        <span>
                          Target: {act.targetValue} {act.targetUnit ?? ''}
                        </span>
                      )}
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    {act.status !== 'COMPLETED' && (
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() =>
                          updateStatus.mutate({
                            id: act.id,
                            status: 'COMPLETED',
                            actualMinutes: act.actualMinutes || act.estimatedMinutes,
                          })
                        }
                      >
                        <CheckCircle2 className="h-3.5 w-3.5 text-success" />
                        Complete
                      </Button>
                    )}
                    {act.status === 'PENDING' && (
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => updateStatus.mutate({ id: act.id, status: 'SKIPPED' })}
                        aria-label="Skip activity"
                      >
                        <SkipForward className="h-3.5 w-3.5" />
                      </Button>
                    )}
                    <Button
                      size="icon"
                      variant="ghost"
                      className="h-8 w-8 text-muted-foreground hover:text-danger"
                      onClick={() => setDeleteTarget(act)}
                      aria-label="Delete activity"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </Button>
                  </div>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}

      <Modal open={modalOpen} title="Create activity" onClose={() => setModalOpen(false)}>
        <form
          className="space-y-4"
          onSubmit={(e) => {
            e.preventDefault()
            if (!name.trim()) return
            createActivity.mutate()
          }}
        >
          <div className="space-y-1.5">
            <Label htmlFor="act-name">Activity name</Label>
            <Input
              id="act-name"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g., Practice GATE PYQs — DBMS"
              required
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <Label htmlFor="act-area">Life area</Label>
              <select
                id="act-area"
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
              <Label htmlFor="act-goal">Linked goal (optional)</Label>
              <select
                id="act-goal"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                value={goalId}
                onChange={(e) => setGoalId(e.target.value)}
              >
                <option value="">None</option>
                {goals.map((g) => (
                  <option key={g.id} value={g.id}>
                    {g.title}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="act-date">Scheduled date</Label>
              <Input
                id="act-date"
                type="date"
                value={scheduledDate}
                onChange={(e) => setScheduledDate(e.target.value)}
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="act-mins">Estimated minutes</Label>
              <Input
                id="act-mins"
                type="number"
                min={1}
                max={1440}
                value={estimatedMinutes}
                onChange={(e) => setEstimatedMinutes(Number(e.target.value))}
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="act-priority">Priority</Label>
              <select
                id="act-priority"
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
              <Label htmlFor="act-type">Tracking type</Label>
              <select
                id="act-type"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                value={trackingType}
                onChange={(e) => setTrackingType(e.target.value as TrackingType)}
              >
                {TRACKING_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>
                    {t.label}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="act-target">Target value (optional)</Label>
              <Input
                id="act-target"
                type="number"
                value={targetValue}
                onChange={(e) => setTargetValue(e.target.value)}
                placeholder="e.g., 30"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="act-unit">Unit (optional)</Label>
              <Input
                id="act-unit"
                value={targetUnit}
                onChange={(e) => setTargetUnit(e.target.value)}
                placeholder="e.g., questions, pages"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={createActivity.isPending}>
              Create activity
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete activity?"
        message={`Remove "${deleteTarget?.name}"?`}
        onConfirm={() => deleteTarget && deleteActivity.mutate(deleteTarget.id)}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  )
}

