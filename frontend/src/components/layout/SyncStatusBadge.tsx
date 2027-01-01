import { useEffect, useState } from 'react'
import { AlertCircle, CheckCircle2, CloudUpload, WifiOff } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { flushOfflineQueue, getPendingOperations } from '@/lib/offline-queue'

export function SyncStatusBadge({ compact = false }: { compact?: boolean }) {
  const [online, setOnline] = useState(() => (typeof navigator !== 'undefined' ? navigator.onLine : true))
  const [pendingCount, setPendingCount] = useState(0)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    const refreshPending = async () => {
      const ops = await getPendingOperations()
      setPendingCount(ops.length)
    }

    const onOnline = async () => {
      setOnline(true)
      const res = await flushOfflineQueue()
      setFailed(res.failed > 0 || res.conflicts > 0)
      await refreshPending()
    }
    const onOffline = () => setOnline(false)

    void refreshPending()
    window.addEventListener('online', onOnline)
    window.addEventListener('offline', onOffline)
    const interval = window.setInterval(() => void refreshPending(), 15_000)

    return () => {
      window.removeEventListener('online', onOnline)
      window.removeEventListener('offline', onOffline)
      window.clearInterval(interval)
    }
  }, [])

  if (!online) {
    if (compact) {
      return (
        <span
          className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-warning/15 text-warning"
          title={`Offline mode${pendingCount > 0 ? ` (${pendingCount} pending)` : ''}.`}
          aria-label="Offline"
        >
          <WifiOff className="h-3.5 w-3.5" />
        </span>
      )
    }
    return (
      <Badge variant="warning" title="Offline mode. Pending records are safely queued in IndexedDB.">
        <WifiOff className="h-3 w-3" />
        Offline{pendingCount > 0 ? ` (${pendingCount})` : ''}
      </Badge>
    )
  }

  if (failed) {
    if (compact) {
      return (
        <span
          className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-danger/15 text-danger"
          title="Sync encountered conflicts or errors."
          aria-label="Sync failed"
        >
          <AlertCircle className="h-3.5 w-3.5" />
        </span>
      )
    }
    return (
      <Badge variant="danger" title="Sync encountered conflicts or errors.">
        <AlertCircle className="h-3 w-3" />
        Sync failed
      </Badge>
    )
  }

  if (pendingCount > 0) {
    if (compact) {
      return (
        <span
          className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-warning/15 text-warning"
          title={`Uploading ${pendingCount} pending offline changes.`}
          aria-label={`Pending (${pendingCount})`}
        >
          <CloudUpload className="h-3.5 w-3.5" />
        </span>
      )
    }
    return (
      <Badge variant="warning" title="Uploading pending offline changes.">
        <CloudUpload className="h-3 w-3" />
        Pending ({pendingCount})
      </Badge>
    )
  }

  if (compact) {
    return (
      <span
        className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-success/15 text-success"
        title="Connected and synced with ORBIT server."
        aria-label="Synced"
      >
        <CheckCircle2 className="h-3.5 w-3.5" />
      </span>
    )
  }

  return (
    <Badge variant="success" title="Connected and synced with ORBIT server.">
      <CheckCircle2 className="h-3 w-3" />
      Synced
    </Badge>
  )
}
