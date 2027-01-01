import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import {
  ArrowLeft,
  CheckCircle2,
  ChevronRight,
  Circle,
  Clock,
  Download,
  Eye,
  FileText,
  FileUp,
  FolderDown,
  HardDrive,
  Map as MapIcon,
  Plus,
  Trash2,
} from 'lucide-react'
import { EmptyState, ErrorState, LoadingSkeleton } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { ConfirmDialog, Modal } from '@/components/ui/modal'
import { useAuth } from '@/contexts/AuthContext'
import { DocumentViewerModal } from '@/features/roadmaps/DocumentViewerModal'
import { ImportWizardModal } from '@/features/roadmaps/ImportWizardModal'
import { apiRequest } from '@/lib/api-client'
import {
  deleteLocalDocumentFile,
  downloadLocalDocument,
  formatBytes,
  getLocalDocumentsForUser,
  isPdfDocument,
  saveDocumentsToPickedFolder,
  saveLocalDocumentFile,
  supportsDirectoryPicker,
  type LocalDocumentRecord,
} from '@/lib/document-vault'
import { formatDurationMinutes } from '@/lib/time'
import type { PriorityLevel, RoadmapItemStatus, RoadmapSummary, RoadmapTree } from '@/types/api'

const NEXT_STATUS: Record<RoadmapItemStatus, RoadmapItemStatus> = {
  NOT_STARTED: 'IN_PROGRESS',
  IN_PROGRESS: 'COMPLETED',
  COMPLETED: 'NOT_STARTED',
}

export function RoadmapsPage() {
  const queryClient = useQueryClient()
  const { user } = useAuth()
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [importOpen, setImportOpen] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<RoadmapSummary | null>(null)
  const [viewingDoc, setViewingDoc] = useState<LocalDocumentRecord | null>(null)

  const [newName, setNewName] = useState('')
  const [newCategory, setNewCategory] = useState('')
  const [newPriority, setNewPriority] = useState<PriorityLevel>('MEDIUM')
  const [newDeadline, setNewDeadline] = useState('')
  const [newPhaseName, setNewPhaseName] = useState('')

  const { data: roadmaps = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ['roadmaps'],
    queryFn: () => apiRequest<RoadmapSummary[]>('/roadmaps'),
  })

  const { data: tree, isLoading: treeLoading } = useQuery({
    queryKey: ['roadmap-tree', selectedId],
    queryFn: () => apiRequest<RoadmapTree>(`/roadmaps/${selectedId}/tree`),
    enabled: Boolean(selectedId),
  })

  const { data: vaultDocs = [] } = useQuery({
    queryKey: ['local-vault-docs', user?.id],
    queryFn: () => (user?.id ? getLocalDocumentsForUser(user.id) : Promise.resolve([])),
    enabled: Boolean(user?.id),
  })

  const totalVaultBytes = vaultDocs.reduce((sum, d) => sum + d.sizeBytes, 0)
  const roadmapVaultDocs = selectedId ? vaultDocs.filter((d) => d.roadmapId === selectedId) : []

  const handleAttachLocalFile = async (file: File | undefined, roadmapId: string | null) => {
    if (!file || !user?.id) return
    if (file.size > 15 * 1024 * 1024) {
      toast.error('Please choose a file smaller than 15 MB.')
      return
    }
    try {
      await saveLocalDocumentFile({
        documentId: `local-${crypto.randomUUID()}`,
        userId: user.id,
        roadmapId,
        file,
      })
      queryClient.invalidateQueries({ queryKey: ['local-vault-docs'] })
      toast.success(`Saved "${file.name}" on this device`)
    } catch {
      toast.error('Could not save file on this device.')
    }
  }

  const handleRemoveLocalFile = async (doc: LocalDocumentRecord) => {
    if (!user?.id) return
    await deleteLocalDocumentFile(doc.documentId, user.id)
    queryClient.invalidateQueries({ queryKey: ['local-vault-docs'] })
    toast.success(`Removed local copy of "${doc.filename}"`)
  }

  const handleSaveAllToFolder = async () => {
    if (vaultDocs.length === 0) return
    try {
      const count = await saveDocumentsToPickedFolder(vaultDocs)
      toast.success(`Saved ${count} file${count === 1 ? '' : 's'} to your chosen folder`)
    } catch (err) {
      if (err instanceof DOMException && err.name === 'AbortError') return
      toast.error(err instanceof Error ? err.message : 'Could not save to folder')
    }
  }

  const createRoadmap = useMutation({
    mutationFn: () =>
      apiRequest<RoadmapSummary>('/roadmaps', {
        method: 'POST',
        body: {
          name: newName.trim(),
          category: newCategory.trim() || null,
          priority: newPriority,
          deadline: newDeadline || null,
        },
      }),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['roadmaps'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      toast.success('Roadmap created')
      setCreateOpen(false)
      setNewName('')
      setNewCategory('')
      setNewDeadline('')
      setSelectedId(created.id)
    },
  })

  const deleteRoadmap = useMutation({
    mutationFn: (id: string) => apiRequest<void>(`/roadmaps/${id}`, { method: 'DELETE' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['roadmaps'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      toast.success('Roadmap deleted')
      if (deleteTarget && selectedId === deleteTarget.id) setSelectedId(null)
      setDeleteTarget(null)
    },
  })

  const addPhase = useMutation({
    mutationFn: (name: string) =>
      apiRequest(`/roadmaps/${selectedId}/phases`, { method: 'POST', body: { name } }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['roadmap-tree', selectedId] })
      setNewPhaseName('')
    },
  })

  const cycleTopicStatus = useMutation({
    mutationFn: ({ topicId, current }: { topicId: string; current: RoadmapItemStatus }) =>
      apiRequest(`/topics/${topicId}/progress`, {
        method: 'PUT',
        body: { status: NEXT_STATUS[current] },
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['roadmap-tree', selectedId] })
      queryClient.invalidateQueries({ queryKey: ['roadmaps'] })
    },
  })

  if (isLoading) return <LoadingSkeleton rows={4} />
  if (isError) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Could not load roadmaps.'}
        onRetry={() => void refetch()}
      />
    )
  }

  // Detail tree view
  if (selectedId) {
    return (
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <Button variant="outline" size="sm" onClick={() => setSelectedId(null)}>
              <ArrowLeft className="h-3.5 w-3.5" />
              All roadmaps
            </Button>
            <div>
              <h2 className="text-xl font-semibold tracking-tight">{tree?.roadmap.name ?? 'Loading...'}</h2>
              {tree && (
                <p className="text-xs text-muted-foreground tabular-nums">
                  {tree.roadmap.completedTopicCount}/{tree.roadmap.topicCount} topics completed ·{' '}
                  {formatDurationMinutes(tree.roadmap.estimatedMinutes)} estimated
                </p>
              )}
            </div>
          </div>
          {tree && (
            <Badge variant="default" className="text-sm tabular-nums px-3 py-1">
              {tree.roadmap.progressPercent}%
            </Badge>
          )}
        </div>

        {treeLoading || !tree ? (
          <LoadingSkeleton rows={4} />
        ) : (
          <div className="space-y-4">
            <div className="neu-inset h-2.5 w-full rounded-full overflow-hidden">
              <div
                className="h-full rounded-full bg-success transition-all"
                style={{ width: `${tree.roadmap.progressPercent}%` }}
              />
            </div>

            {/* Device-local PDF / Document Vault for this roadmap */}
            <Card>
              <CardHeader className="pb-2 flex flex-row items-center justify-between gap-2 space-y-0">
                <div className="min-w-0">
                  <CardTitle className="text-sm flex items-center gap-2">
                    <HardDrive className="h-4 w-4 text-primary shrink-0" />
                    Roadmap PDFs &amp; Files (This Device)
                  </CardTitle>
                  <CardDescription className="text-[11px]">
                    Stored privately on this device for instant PDF viewing — zero database bloat.
                  </CardDescription>
                </div>
                <label className="cursor-pointer shrink-0">
                  <span className="inline-flex items-center gap-1.5 rounded-full border border-border px-3 py-1.5 text-xs font-semibold hover:bg-white/40 dark:hover:bg-white/10 transition-colors">
                    <Plus className="h-3.5 w-3.5" />
                    Attach PDF
                  </span>
                  <input
                    type="file"
                    className="hidden"
                    accept=".pdf,.docx,.xlsx,.xls,.csv,.md,.markdown,.txt"
                    onChange={(e) => {
                      void handleAttachLocalFile(e.target.files?.[0], selectedId)
                      e.target.value = ''
                    }}
                  />
                </label>
              </CardHeader>
              <CardContent>
                {roadmapVaultDocs.length === 0 ? (
                  <p className="text-xs text-muted-foreground">
                    No files stored on this device for this roadmap yet. Attach a PDF copy anytime to open it here.
                  </p>
                ) : (
                  <div className="space-y-2">
                    {roadmapVaultDocs.map((doc) => (
                      <div
                        key={doc.documentId}
                        className="neu-inset flex flex-wrap items-center justify-between gap-2 rounded-[16px] px-3.5 py-2.5"
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <FileText className="h-4 w-4 text-primary shrink-0" />
                          <div className="min-w-0">
                            <p className="truncate text-xs font-semibold text-foreground">{doc.filename}</p>
                            <p className="text-[10px] text-muted-foreground tabular-nums">
                              {formatBytes(doc.sizeBytes)} · {isPdfDocument(doc) ? 'PDF' : 'File'}
                            </p>
                          </div>
                        </div>
                        <div className="flex items-center gap-1.5">
                          <Button size="sm" variant="outline" onClick={() => setViewingDoc(doc)}>
                            <Eye className="h-3.5 w-3.5" />
                            {isPdfDocument(doc) ? 'View PDF' : 'Open'}
                          </Button>
                          <Button
                            size="icon"
                            variant="ghost"
                            className="h-8 w-8"
                            onClick={() => downloadLocalDocument(doc)}
                            aria-label="Download file"
                          >
                            <Download className="h-3.5 w-3.5" />
                          </Button>
                          <Button
                            size="icon"
                            variant="ghost"
                            className="h-8 w-8 text-muted-foreground hover:text-danger"
                            onClick={() => void handleRemoveLocalFile(doc)}
                            aria-label="Remove local file"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </Button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </CardContent>
            </Card>

            {tree.phases.length === 0 ? (
              <EmptyState
                icon={MapIcon}
                title="No phases yet"
                description="Add a phase below to start organizing subjects, topics, and tasks."
              />
            ) : (
              tree.phases.map((phase) => (
                <Card key={phase.id}>
                  <CardHeader className="pb-2">
                    <CardTitle className="text-base text-primary">{phase.name}</CardTitle>
                  </CardHeader>
                  <CardContent className="space-y-3">
                    {phase.subjects.map((subject) => (
                      <div key={subject.id} className="space-y-1.5">
                        <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                          {subject.name}
                        </p>
                        <div className="space-y-1">
                          {subject.topics.map((topic) => (
                            <div
                              key={topic.id}
                              className="rounded-control border border-border px-3 py-2.5 space-y-1"
                            >
                              <div className="flex items-center justify-between gap-2">
                                <button
                                  type="button"
                                  onClick={() =>
                                    cycleTopicStatus.mutate({
                                      topicId: topic.id,
                                      current: topic.status,
                                    })
                                  }
                                  className="flex items-center gap-2 text-left min-w-0"
                                  title="Click to cycle status: Not Started → In Progress → Completed"
                                >
                                  {topic.status === 'COMPLETED' ? (
                                    <CheckCircle2 className="h-4 w-4 text-success shrink-0" />
                                  ) : topic.status === 'IN_PROGRESS' ? (
                                    <Clock className="h-4 w-4 text-warning shrink-0" />
                                  ) : (
                                    <Circle className="h-4 w-4 text-muted-foreground shrink-0" />
                                  )}
                                  <span
                                    className={`text-sm font-medium truncate ${
                                      topic.status === 'COMPLETED'
                                        ? 'line-through text-muted-foreground'
                                        : ''
                                    }`}
                                  >
                                    {topic.name}
                                  </span>
                                </button>
                                <div className="flex items-center gap-1.5 shrink-0">
                                  {topic.practiceRequired && <Badge variant="muted">Practice</Badge>}
                                  <span className="text-xs text-muted-foreground tabular-nums">
                                    {formatDurationMinutes(topic.estimatedMinutes)}
                                  </span>
                                </div>
                              </div>
                              {topic.subtopics.length > 0 && (
                                <div className="pl-6 flex flex-wrap gap-1.5 pt-1">
                                  {topic.subtopics.map((st) => (
                                    <Badge key={st.id} variant="muted" className="text-[11px]">
                                      {st.name}
                                    </Badge>
                                  ))}
                                </div>
                              )}
                            </div>
                          ))}
                        </div>
                      </div>
                    ))}
                  </CardContent>
                </Card>
              ))
            )}

            <form
              className="flex gap-2"
              onSubmit={(e) => {
                e.preventDefault()
                if (!newPhaseName.trim()) return
                addPhase.mutate(newPhaseName.trim())
              }}
            >
              <Input
                placeholder="Add new phase (e.g., Phase 2: Revision & Mocks)..."
                value={newPhaseName}
                onChange={(e) => setNewPhaseName(e.target.value)}
              />
              <Button type="submit" variant="outline" disabled={addPhase.isPending}>
                <Plus className="h-4 w-4" />
                Add phase
              </Button>
            </form>
          </div>
        )}

        <DocumentViewerModal document={viewingDoc} onClose={() => setViewingDoc(null)} />
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">My Roadmaps</h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Manage unlimited independent learning roadmaps. Import PDF, DOCX, XLSX, CSV, Markdown, TXT, or raw text.
          </p>
        </div>
        <div className="flex gap-2">
          <Button size="sm" variant="outline" onClick={() => setImportOpen(true)}>
            <FileUp className="h-4 w-4" />
            Import document
          </Button>
          <Button size="sm" onClick={() => setCreateOpen(true)}>
            <Plus className="h-4 w-4" />
            New roadmap
          </Button>
        </div>
      </div>

      {roadmaps.length === 0 ? (
        <EmptyState
          icon={MapIcon}
          title="No roadmaps yet"
          description="Import GATE, Java Full Stack, DSA, System Design, or any custom syllabus from a file or pasted text."
          actionLabel="Import your first roadmap"
          onAction={() => setImportOpen(true)}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {roadmaps.map((rm) => (
            <Card key={rm.id} className="flex flex-col">
              <CardHeader className="pb-2">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <CardTitle className="text-base truncate">{rm.name}</CardTitle>
                    <CardDescription>
                      {rm.category ? `${rm.category} · ` : ''}
                      {rm.deadline ? `Due ${rm.deadline}` : 'No deadline'}
                    </CardDescription>
                  </div>
                  <Button
                    variant="ghost"
                    size="icon"
                    className="h-7 w-7 text-muted-foreground hover:text-danger shrink-0"
                    onClick={() => setDeleteTarget(rm)}
                    aria-label="Delete roadmap"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </Button>
                </div>
              </CardHeader>
              <CardContent className="mt-auto space-y-3">
                <div className="space-y-1">
                  <div className="flex justify-between text-xs tabular-nums">
                    <span className="text-muted-foreground">
                      {rm.completedTopicCount}/{rm.topicCount} topics
                    </span>
                    <span className="font-semibold">{rm.progressPercent}%</span>
                  </div>
                  <div className="neu-inset h-2.5 w-full rounded-full overflow-hidden">
                    <div
                      className="h-full rounded-full bg-success transition-all"
                      style={{ width: `${rm.progressPercent}%` }}
                    />
                  </div>
                </div>
                <div className="flex items-center justify-between pt-2 border-t border-border/60">
                  <Badge variant="muted">{rm.priority}</Badge>
                  <Button size="sm" variant="ghost" onClick={() => setSelectedId(rm.id)}>
                    Open tree
                    <ChevronRight className="h-3.5 w-3.5" />
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <ImportWizardModal
        open={importOpen}
        onClose={() => setImportOpen(false)}
        onImported={(id) => setSelectedId(id)}
      />

      <Modal open={createOpen} title="Create blank roadmap" onClose={() => setCreateOpen(false)}>
        <form
          className="space-y-4"
          onSubmit={(e) => {
            e.preventDefault()
            if (!newName.trim()) return
            createRoadmap.mutate()
          }}
        >
          <div className="space-y-1.5">
            <Label htmlFor="rm-name">Name</Label>
            <Input
              id="rm-name"
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="e.g., System Design"
              required
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <Label htmlFor="rm-cat">Category</Label>
              <Input
                id="rm-cat"
                value={newCategory}
                onChange={(e) => setNewCategory(e.target.value)}
                placeholder="Optional"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="rm-priority">Priority</Label>
              <select
                id="rm-priority"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                value={newPriority}
                onChange={(e) => setNewPriority(e.target.value as PriorityLevel)}
              >
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
                <option value="CRITICAL">Critical</option>
              </select>
            </div>
            <div className="space-y-1.5 sm:col-span-2">
              <Label htmlFor="rm-deadline">Deadline (optional)</Label>
              <Input
                id="rm-deadline"
                type="date"
                value={newDeadline}
                onChange={(e) => setNewDeadline(e.target.value)}
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={createRoadmap.isPending}>
              Create roadmap
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete roadmap?"
        message={`Delete "${deleteTarget?.name}" and its phases/topics?`}
        onConfirm={() => deleteTarget && deleteRoadmap.mutate(deleteTarget.id)}
        onCancel={() => setDeleteTarget(null)}
      />

      {/* Local File Vault (Device Storage) */}
      <Card>
        <CardHeader className="pb-2 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between space-y-0">
          <div>
            <CardTitle className="text-base flex items-center gap-2">
              <HardDrive className="h-4 w-4 text-primary" />
              Local File Vault (Saved on This Device)
            </CardTitle>
            <CardDescription className="text-xs">
              {vaultDocs.length === 0
                ? 'Uploaded PDFs and roadmap files are saved privately on this device for instant viewing without filling your cloud database.'
                : `${vaultDocs.length} file${vaultDocs.length === 1 ? '' : 's'} · ${formatBytes(totalVaultBytes)} stored on this device.`}
            </CardDescription>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {vaultDocs.length > 0 && supportsDirectoryPicker() && (
              <Button size="sm" variant="outline" onClick={() => void handleSaveAllToFolder()}>
                <FolderDown className="h-3.5 w-3.5" />
                Save all to folder
              </Button>
            )}
            <label className="cursor-pointer">
              <span className="inline-flex items-center gap-1.5 rounded-full border border-border px-3 py-1.5 text-xs font-semibold hover:bg-white/40 dark:hover:bg-white/10 transition-colors">
                <Plus className="h-3.5 w-3.5" />
                Add PDF
              </span>
              <input
                type="file"
                className="hidden"
                accept=".pdf,.docx,.xlsx,.xls,.csv,.md,.markdown,.txt"
                onChange={(e) => {
                  void handleAttachLocalFile(e.target.files?.[0], null)
                  e.target.value = ''
                }}
              />
            </label>
          </div>
        </CardHeader>
        {vaultDocs.length > 0 && (
          <CardContent className="space-y-2">
            {vaultDocs.map((doc) => {
              const linked = doc.roadmapId ? roadmaps.find((r) => r.id === doc.roadmapId) : null
              return (
                <div
                  key={doc.documentId}
                  className="neu-inset flex flex-wrap items-center justify-between gap-2 rounded-[16px] px-3.5 py-2.5"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <FileText className="h-4 w-4 text-primary shrink-0" />
                    <div className="min-w-0">
                      <p className="truncate text-xs font-semibold text-foreground">{doc.filename}</p>
                      <p className="text-[10px] text-muted-foreground tabular-nums">
                        {formatBytes(doc.sizeBytes)}
                        {linked ? ` · ${linked.name}` : ' · Unlinked'}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <Button size="sm" variant="outline" onClick={() => setViewingDoc(doc)}>
                      <Eye className="h-3.5 w-3.5" />
                      {isPdfDocument(doc) ? 'View PDF' : 'Open'}
                    </Button>
                    <Button
                      size="icon"
                      variant="ghost"
                      className="h-8 w-8"
                      onClick={() => downloadLocalDocument(doc)}
                      aria-label="Download file"
                    >
                      <Download className="h-3.5 w-3.5" />
                    </Button>
                    <Button
                      size="icon"
                      variant="ghost"
                      className="h-8 w-8 text-muted-foreground hover:text-danger"
                      onClick={() => void handleRemoveLocalFile(doc)}
                      aria-label="Remove local file"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </Button>
                  </div>
                </div>
              )
            })}
          </CardContent>
        )}
      </Card>

      <DocumentViewerModal document={viewingDoc} onClose={() => setViewingDoc(null)} />
    </div>
  )
}

