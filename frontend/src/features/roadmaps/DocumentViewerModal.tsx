import { useEffect, useState } from 'react'
import { Download, ExternalLink, FileText, X } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  downloadLocalDocument,
  formatBytes,
  isPdfDocument,
  isTextDocument,
  type LocalDocumentRecord,
} from '@/lib/document-vault'

export function DocumentViewerModal({
  document: doc,
  onClose,
}: {
  document: LocalDocumentRecord | null
  onClose: () => void
}) {
  const [blobUrl, setBlobUrl] = useState<string | null>(null)
  const [textPreview, setTextPreview] = useState<string | null>(null)

  useEffect(() => {
    if (!doc) {
      setBlobUrl(null)
      setTextPreview(null)
      return
    }

    const typedBlob = new Blob([doc.blob], { type: doc.mimeType })
    const url = URL.createObjectURL(typedBlob)
    setBlobUrl(url)

    let cancelled = false
    if (isTextDocument(doc)) {
      typedBlob
        .text()
        .then((txt) => {
          if (!cancelled) setTextPreview(txt.slice(0, 60_000))
        })
        .catch(() => {
          if (!cancelled) setTextPreview(null)
        })
    } else {
      setTextPreview(null)
    }

    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', handleKey)

    return () => {
      cancelled = true
      window.removeEventListener('keydown', handleKey)
      URL.revokeObjectURL(url)
    }
  }, [doc, onClose])

  if (!doc) return null

  const pdf = isPdfDocument(doc)
  const text = isTextDocument(doc)

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/45 backdrop-blur-sm p-3 sm:p-6"
      role="dialog"
      aria-modal="true"
      aria-label={`View ${doc.filename}`}
    >
      <div className="neu-float flex flex-col w-full max-w-5xl h-[88vh] rounded-[26px] overflow-hidden">
        {/* Header */}
        <div className="flex flex-wrap items-center justify-between gap-2 px-5 py-3.5 border-b border-border/60">
          <div className="flex items-center gap-2.5 min-w-0">
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary/15 text-primary">
              <FileText className="h-4 w-4" />
            </span>
            <div className="min-w-0">
              <p className="truncate text-sm font-semibold text-foreground">{doc.filename}</p>
              <p className="text-[11px] text-muted-foreground tabular-nums">
                {formatBytes(doc.sizeBytes)} · Saved on this device
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            {blobUrl && pdf && (
              <Button
                size="sm"
                variant="outline"
                onClick={() => window.open(blobUrl, '_blank', 'noopener,noreferrer')}
              >
                <ExternalLink className="h-3.5 w-3.5" />
                <span className="hidden sm:inline">Open PDF</span>
              </Button>
            )}
            <Button size="sm" variant="outline" onClick={() => downloadLocalDocument(doc)}>
              <Download className="h-3.5 w-3.5" />
              <span className="hidden sm:inline">Download</span>
            </Button>
            <Button size="icon" variant="outline" className="h-8 w-8" onClick={onClose} aria-label="Close viewer">
              <X className="h-4 w-4" />
            </Button>
          </div>
        </div>

        {/* Viewer Body */}
        <div className="flex-1 min-h-0 bg-surface-muted/40 overflow-auto">
          {pdf && blobUrl ? (
            <div className="flex flex-col h-full">
              <iframe
                src={blobUrl}
                title={doc.filename}
                className="w-full flex-1 border-0 bg-white"
              />
              <div className="sm:hidden px-4 py-2.5 text-center border-t border-border/50 text-[11px] text-muted-foreground">
                On mobile, tap <strong>Open PDF</strong> (top icon) or <strong>Download</strong> if your browser prefers a native PDF viewer.
              </div>
            </div>
          ) : text ? (
            <pre className="p-5 text-xs font-mono whitespace-pre-wrap break-words text-foreground leading-relaxed">
              {textPreview ?? 'Loading preview...'}
            </pre>
          ) : (
            <div className="flex flex-col items-center justify-center h-full text-center px-6 py-10 gap-3">
              <FileText className="h-10 w-10 text-muted-foreground" />
              <p className="text-sm font-semibold">{doc.filename}</p>
              <p className="text-xs text-muted-foreground max-w-sm">
                This file format ({doc.mimeType}) cannot be previewed directly inside the browser. Tap Download to open it in its native app.
              </p>
              <Button size="sm" onClick={() => downloadLocalDocument(doc)}>
                <Download className="h-4 w-4" />
                Download file
              </Button>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
