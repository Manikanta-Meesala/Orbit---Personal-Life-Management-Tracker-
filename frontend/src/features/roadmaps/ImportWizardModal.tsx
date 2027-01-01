import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { AlertTriangle, FileUp, Loader2, Trash2 } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Modal } from '@/components/ui/modal'
import { useAuth } from '@/contexts/AuthContext'
import { apiRequest } from '@/lib/api-client'
import { linkLocalDocumentToRoadmap, saveLocalDocumentFile } from '@/lib/document-vault'
import type { ImportedDocument, ParsedRoadmapPreview, RoadmapTree } from '@/types/api'

export function ImportWizardModal({
  open,
  onClose,
  onImported,
}: {
  open: boolean
  onClose: () => void
  onImported: (roadmapId: string) => void
}) {
  const queryClient = useQueryClient()
  const { user } = useAuth()
  const [mode, setMode] = useState<'file' | 'text'>('file')
  const [roadmapName, setRoadmapName] = useState('')
  const [category, setCategory] = useState('')
  const [rawText, setRawText] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [doc, setDoc] = useState<ImportedDocument | null>(null)
  const [editedPreview, setEditedPreview] = useState<ParsedRoadmapPreview | null>(null)

  const parseMutation = useMutation({
    mutationFn: async () => {
      if (mode === 'file') {
        if (!file) throw new Error('Select a file first.')
        const fd = new FormData()
        fd.append('file', file)
        const params = new URLSearchParams()
        if (roadmapName.trim()) params.set('roadmapName', roadmapName.trim())
        if (category.trim()) params.set('category', category.trim())
        const qs = params.toString()
        return apiRequest<ImportedDocument>(`/documents/upload${qs ? `?${qs}` : ''}`, {
          method: 'POST',
          body: fd,
        })
      }
      return apiRequest<ImportedDocument>('/documents/parse-text', {
        method: 'POST',
        body: {
          roadmapName: roadmapName.trim() || 'Imported Roadmap',
          rawText,
          category: category.trim() || null,
        },
      })
    },
    onSuccess: async (result) => {
      if (mode === 'file' && file && user?.id) {
        try {
          await saveLocalDocumentFile({
            documentId: result.id,
            userId: user.id,
            file,
          })
        } catch {
          // Non-fatal: structured preview still works even if device storage is full/blocked
        }
      }
      setDoc(result)
      setEditedPreview(result.preview)
      toast.success(
        mode === 'file'
          ? 'Preview ready · Original file saved locally on this device'
          : 'Parsed preview ready for review',
      )
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Failed to parse document'),
  })

  const commitMutation = useMutation({
    mutationFn: async () => {
      if (!doc || !editedPreview) throw new Error('No preview to save.')
      return apiRequest<RoadmapTree>(`/documents/${doc.id}/commit`, {
        method: 'POST',
        body: { editedPreview },
      })
    },
    onSuccess: async (tree) => {
      if (doc && user?.id) {
        try {
          await linkLocalDocumentToRoadmap(doc.id, user.id, tree.roadmap.id)
        } catch {
          // Non-fatal
        }
      }
      queryClient.invalidateQueries({ queryKey: ['roadmaps'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      queryClient.invalidateQueries({ queryKey: ['local-vault-docs'] })
      toast.success(`Imported "${tree.roadmap.name}" (all topics start as Not Started)`)
      resetAndClose()
      onImported(tree.roadmap.id)
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Failed to commit roadmap'),
  })

  const resetAndClose = () => {
    setDoc(null)
    setEditedPreview(null)
    setFile(null)
    setRawText('')
    setRoadmapName('')
    setCategory('')
    onClose()
  }

  const updateTopic = (pIdx: number, sIdx: number, tIdx: number, name: string, minutes: number) => {
    if (!editedPreview) return
    const phases = editedPreview.phases.map((p, pi) =>
      pi !== pIdx
        ? p
        : {
            ...p,
            subjects: p.subjects.map((s, si) =>
              si !== sIdx
                ? s
                : {
                    ...s,
                    topics: s.topics.map((t, ti) =>
                      ti !== tIdx ? t : { ...t, name, estimatedMinutes: Math.max(5, minutes) },
                    ),
                  },
            ),
          },
    )
    setEditedPreview({ ...editedPreview, phases })
  }

  const removeTopic = (pIdx: number, sIdx: number, tIdx: number) => {
    if (!editedPreview) return
    const phases = editedPreview.phases.map((p, pi) =>
      pi !== pIdx
        ? p
        : {
            ...p,
            subjects: p.subjects.map((s, si) =>
              si !== sIdx ? s : { ...s, topics: s.topics.filter((_, ti) => ti !== tIdx) },
            ),
          },
    )
    setEditedPreview({ ...editedPreview, phases })
  }

  return (
    <Modal
      open={open}
      title="Import Learning Roadmap"
      description="Zero-AI heuristic extractor supporting PDF, DOCX, XLSX, CSV, Markdown, TXT, or pasted text. Preview and edit before saving."
      onClose={resetAndClose}
    >
      {!editedPreview ? (
        <div className="space-y-4">
          <div className="flex gap-2">
            <Button
              size="sm"
              variant={mode === 'file' ? 'default' : 'outline'}
              onClick={() => setMode('file')}
            >
              Upload file
            </Button>
            <Button
              size="sm"
              variant={mode === 'text' ? 'default' : 'outline'}
              onClick={() => setMode('text')}
            >
              Paste text / Markdown
            </Button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <Label htmlFor="imp-name">Roadmap name</Label>
              <Input
                id="imp-name"
                value={roadmapName}
                onChange={(e) => setRoadmapName(e.target.value)}
                placeholder="e.g., GATE CSE 2027"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="imp-cat">Category (optional)</Label>
              <Input
                id="imp-cat"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                placeholder="e.g., Exam Prep"
              />
            </div>
          </div>

          {mode === 'file' ? (
            <label className="flex flex-col items-center justify-center rounded-card border border-dashed border-border bg-surface-muted/50 px-4 py-8 cursor-pointer hover:bg-surface-muted transition-colors text-center">
              <FileUp className="h-6 w-6 text-primary mb-2" />
              <span className="text-sm font-medium">
                {file ? file.name : 'Choose PDF, DOCX, XLSX, CSV, MD, or TXT'}
              </span>
              <span className="text-xs text-muted-foreground mt-1">
                Max 15 MB · Original saved on this device · Topics synced to Neon cloud
              </span>
              <input
                type="file"
                className="hidden"
                accept=".pdf,.docx,.xlsx,.xls,.csv,.md,.markdown,.txt"
                onChange={(e) => setFile(e.target.files?.[0] ?? null)}
              />
            </label>
          ) : (
            <div className="space-y-1.5">
              <Label htmlFor="imp-text">Roadmap outline</Label>
              <textarea
                id="imp-text"
                rows={8}
                className="w-full rounded-control border border-border bg-surface p-3 text-xs font-mono focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                placeholder={`# Phase 1: Core CS\n## DBMS\n- ER Modeling (2h) [practice]\n- Normalization (90m)\n  - Functional Dependencies`}
                value={rawText}
                onChange={(e) => setRawText(e.target.value)}
              />
            </div>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={resetAndClose}>
              Cancel
            </Button>
            <Button
              disabled={parseMutation.isPending || (mode === 'file' ? !file : !rawText.trim())}
              onClick={() => parseMutation.mutate()}
            >
              {parseMutation.isPending && <Loader2 className="h-4 w-4 animate-spin" />}
              Extract preview
            </Button>
          </div>
        </div>
      ) : (
        <div className="space-y-4">
          {doc?.duplicateDetected && (
            <div className="flex items-start gap-2 rounded-control border border-warning/40 bg-warning/10 p-3 text-xs text-foreground">
              <AlertTriangle className="h-4 w-4 text-warning shrink-0 mt-0.5" />
              <span>
                Duplicate detected. Saving will create a <strong>separate new roadmap</strong> and will never overwrite existing data.
              </span>
            </div>
          )}

          {doc && doc.warnings.length > 0 && (
            <div className="rounded-control border border-border bg-surface-muted p-3 space-y-1">
              <p className="text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                Parser notes
              </p>
              {doc.warnings.map((w, i) => (
                <p key={i} className="text-xs text-muted-foreground">
                  • {w}
                </p>
              ))}
            </div>
          )}

          <div className="space-y-1.5">
            <Label htmlFor="prev-name">Roadmap title (editable)</Label>
            <Input
              id="prev-name"
              value={editedPreview.roadmapName}
              onChange={(e) => setEditedPreview({ ...editedPreview, roadmapName: e.target.value })}
            />
          </div>

          <div className="space-y-3 max-h-72 overflow-y-auto pr-1">
            {editedPreview.phases.map((phase, pIdx) => (
              <div key={pIdx} className="rounded-control border border-border p-3 space-y-2">
                <p className="text-xs font-semibold text-primary">{phase.name}</p>
                {phase.subjects.map((subject, sIdx) => (
                  <div key={sIdx} className="pl-2 space-y-1.5">
                    <p className="text-xs font-medium text-foreground">{subject.name}</p>
                    {subject.topics.map((topic, tIdx) => (
                      <div key={tIdx} className="flex items-center gap-2">
                        <Input
                          className="h-7 text-xs flex-1"
                          value={topic.name}
                          onChange={(e) =>
                            updateTopic(pIdx, sIdx, tIdx, e.target.value, topic.estimatedMinutes)
                          }
                        />
                        <Input
                          className="h-7 text-xs w-16 tabular-nums"
                          type="number"
                          min={5}
                          value={topic.estimatedMinutes}
                          onChange={(e) =>
                            updateTopic(pIdx, sIdx, tIdx, topic.name, Number(e.target.value))
                          }
                          aria-label="Estimated minutes"
                        />
                        <span className="text-[10px] text-muted-foreground">m</span>
                        {topic.practiceRequired && <Badge variant="muted">Practice</Badge>}
                        <Button
                          variant="ghost"
                          size="icon"
                          className="h-7 w-7 text-muted-foreground hover:text-danger"
                          onClick={() => removeTopic(pIdx, sIdx, tIdx)}
                          aria-label="Remove topic"
                        >
                          <Trash2 className="h-3 w-3" />
                        </Button>
                      </div>
                    ))}
                  </div>
                ))}
              </div>
            ))}
          </div>

          <div className="flex items-center justify-between pt-2 border-t border-border">
            <Button variant="ghost" size="sm" onClick={() => setEditedPreview(null)}>
              Back
            </Button>
            <div className="flex gap-2">
              <Button variant="outline" size="sm" onClick={resetAndClose}>
                Cancel
              </Button>
              <Button
                size="sm"
                disabled={commitMutation.isPending}
                onClick={() => commitMutation.mutate()}
              >
                {commitMutation.isPending && <Loader2 className="h-4 w-4 animate-spin" />}
                Save as new roadmap
              </Button>
            </div>
          </div>
        </div>
      )}
    </Modal>
  )
}

