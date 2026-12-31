import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { Layers, Pencil, Plus, Trash2 } from 'lucide-react'
import { EmptyState, ErrorState, LoadingSkeleton } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { ConfirmDialog, Modal } from '@/components/ui/modal'
import { apiRequest } from '@/lib/api-client'
import type { LifeArea } from '@/types/api'

const AREA_COLORS = [
  '#4F46E5',
  '#2563EB',
  '#059669',
  '#0D9488',
  '#7C3AED',
  '#D97706',
  '#0284C7',
  '#E11D48',
  '#475569',
  '#0891B2',
  '#EC4899',
  '#EA580C',
]

export function LifeAreasPage() {
  const queryClient = useQueryClient()
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<LifeArea | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<LifeArea | null>(null)

  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [color, setColor] = useState('#4F46E5')
  const [priority, setPriority] = useState(3)

  const { data = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ['life-areas'],
    queryFn: () => apiRequest<LifeArea[]>('/life-areas'),
  })

  const saveMutation = useMutation({
    mutationFn: () => {
      const payload = {
        name: name.trim(),
        description: description.trim() || null,
        color,
        priority,
        icon: editing?.icon ?? 'layers',
      }
      return editing
        ? apiRequest<LifeArea>(`/life-areas/${editing.id}`, { method: 'PUT', body: payload })
        : apiRequest<LifeArea>('/life-areas', { method: 'POST', body: payload })
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['life-areas'] })
      toast.success(editing ? 'Life area updated' : 'Life area created')
      closeModal()
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Failed to save life area'),
  })

  const deleteMutation = useMutation({
    mutationFn: (id: string) => apiRequest<void>(`/life-areas/${id}`, { method: 'DELETE' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['life-areas'] })
      toast.success('Life area deleted')
      setDeleteTarget(null)
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Failed to delete life area'),
  })

  const openCreate = () => {
    setEditing(null)
    setName('')
    setDescription('')
    setColor('#4F46E5')
    setPriority(3)
    setModalOpen(true)
  }

  const openEdit = (area: LifeArea) => {
    setEditing(area)
    setName(area.name)
    setDescription(area.description ?? '')
    setColor(area.color)
    setPriority(area.priority)
    setModalOpen(true)
  }

  const closeModal = () => {
    setModalOpen(false)
    setEditing(null)
  }

  if (isLoading) return <LoadingSkeleton rows={4} />
  if (isError) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Could not load life areas.'}
        onRetry={() => void refetch()}
      />
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Life Areas</h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Organize goals, activities, and habits into customizable categories.
          </p>
        </div>
        <Button size="sm" onClick={openCreate}>
          <Plus className="h-4 w-4" />
          New life area
        </Button>
      </div>

      {data.length === 0 ? (
        <EmptyState
          icon={Layers}
          title="No life areas yet"
          description="Create your first category to start organizing your goals, routines, and activities."
          actionLabel="Create life area"
          onAction={openCreate}
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {data.map((area) => (
            <Card key={area.id} className="group flex flex-col">
              <CardHeader className="pb-2">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <span
                      className="h-3 w-3 rounded-full shrink-0"
                      style={{ backgroundColor: area.color }}
                    />
                    <CardTitle className="truncate">{area.name}</CardTitle>
                  </div>
                  <div className="flex items-center gap-1 shrink-0">
                    <Button
                      variant="ghost"
                      size="icon"
                      className="h-7 w-7"
                      onClick={() => openEdit(area)}
                      aria-label={`Edit ${area.name}`}
                    >
                      <Pencil className="h-3.5 w-3.5" />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon"
                      className="h-7 w-7 text-muted-foreground hover:text-danger"
                      onClick={() => setDeleteTarget(area)}
                      aria-label={`Delete ${area.name}`}
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </Button>
                  </div>
                </div>
                {area.description && (
                  <CardDescription className="line-clamp-2 pt-1">{area.description}</CardDescription>
                )}
              </CardHeader>
              <CardContent className="mt-auto pt-3 flex items-center justify-between border-t border-border/60">
                <div className="flex items-center gap-3 text-xs text-muted-foreground tabular-nums">
                  <span>{area.goalsCount} goals</span>
                  <span>{area.activitiesCount} tasks</span>
                  <span>{area.habitsCount} habits</span>
                </div>
                <Badge variant="muted">P{area.priority}</Badge>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Modal
        open={modalOpen}
        title={editing ? 'Edit life area' : 'Create life area'}
        description="Every category is independently configurable."
        onClose={closeModal}
      >
        <form
          className="space-y-4"
          onSubmit={(e) => {
            e.preventDefault()
            if (!name.trim()) return
            saveMutation.mutate()
          }}
        >
          <div className="space-y-1.5">
            <Label htmlFor="area-name">Name</Label>
            <Input
              id="area-name"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g., Creative Writing"
              required
            />
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="area-desc">Description</Label>
            <Input
              id="area-desc"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Optional description"
            />
          </div>
          <div className="space-y-1.5">
            <Label>Color</Label>
            <div className="flex flex-wrap gap-2">
              {AREA_COLORS.map((hex) => (
                <button
                  key={hex}
                  type="button"
                  onClick={() => setColor(hex)}
                  className={`h-6 w-6 rounded-full border-2 transition-transform ${
                    color === hex ? 'border-foreground scale-110' : 'border-transparent'
                  }`}
                  style={{ backgroundColor: hex }}
                  aria-label={`Select color ${hex}`}
                />
              ))}
            </div>
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="area-priority">Priority (1 low – 5 highest)</Label>
            <Input
              id="area-priority"
              type="number"
              min={1}
              max={5}
              value={priority}
              onChange={(e) => setPriority(Number(e.target.value))}
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={closeModal}>
              Cancel
            </Button>
            <Button type="submit" disabled={saveMutation.isPending}>
              {editing ? 'Save changes' : 'Create'}
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete life area?"
        message={`Remove "${deleteTarget?.name}"? Existing linked goals and activities will be kept uncategorized.`}
        onConfirm={() => deleteTarget && deleteMutation.mutate(deleteTarget.id)}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  )
}

