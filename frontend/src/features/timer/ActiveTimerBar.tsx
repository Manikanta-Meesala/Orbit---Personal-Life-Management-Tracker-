import { useEffect, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { Pause, Play, Square, Timer } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { apiRequest } from '@/lib/api-client'

interface ActiveSession {
  id: string
  title: string
  status: 'RUNNING' | 'PAUSED' | 'STOPPED'
  activeSeconds: number
  pausedSeconds: number
  interruptionCount: number
  serverNowUtc: string
}

function formatClock(totalSeconds: number): string {
  const s = Math.max(0, Math.floor(totalSeconds))
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  const sec = s % 60
  return [h, m, sec].map((v) => String(v).padStart(2, '0')).join(':')
}

export function ActiveTimerBar() {
  const queryClient = useQueryClient()
  const [tickOffset, setTickOffset] = useState(0)

  const { data: session } = useQuery<ActiveSession | null>({
    queryKey: ['active-session'],
    queryFn: async () => {
      try {
        return (await apiRequest<ActiveSession | undefined>('/sessions/active')) ?? null
      } catch {
        return null
      }
    },
    refetchInterval: 30_000,
  })

  useEffect(() => {
    setTickOffset(0)
    if (!session || session.status !== 'RUNNING') return
    const t = window.setInterval(() => setTickOffset((prev) => prev + 1), 1000)
    return () => window.clearInterval(t)
  }, [session?.id, session?.status, session?.activeSeconds])

  const controlMutation = useMutation({
    mutationFn: ({ id, action }: { id: string; action: 'pause' | 'resume' | 'stop' }) =>
      apiRequest<ActiveSession>(`/sessions/${id}/${action}`, { method: 'POST' }),
    onSuccess: (updated, vars) => {
      if (vars.action === 'stop') {
        queryClient.setQueryData(['active-session'], null)
        toast.success(`Session saved (${formatClock(updated.activeSeconds)} active)`)
      } else {
        queryClient.setQueryData(['active-session'], updated)
      }
      setTickOffset(0)
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Timer action failed'),
  })

  if (!session) return null

  const displayedSeconds = session.activeSeconds + (session.status === 'RUNNING' ? tickOffset : 0)

  return (
    <div className="flex items-center gap-2 rounded-control border border-primary/30 bg-primary/10 px-2.5 py-1">
      <Timer className="h-3.5 w-3.5 text-primary shrink-0" />
      <span className="hidden sm:inline text-xs font-medium max-w-[120px] truncate">{session.title}</span>
      <Badge variant={session.status === 'RUNNING' ? 'default' : 'warning'} className="tabular-nums">
        {formatClock(displayedSeconds)}
      </Badge>
      {session.status === 'RUNNING' ? (
        <Button
          size="icon"
          variant="ghost"
          className="h-6 w-6"
          onClick={() => controlMutation.mutate({ id: session.id, action: 'pause' })}
          aria-label="Pause timer"
        >
          <Pause className="h-3 w-3" />
        </Button>
      ) : (
        <Button
          size="icon"
          variant="ghost"
          className="h-6 w-6"
          onClick={() => controlMutation.mutate({ id: session.id, action: 'resume' })}
          aria-label="Resume timer"
        >
          <Play className="h-3 w-3" />
        </Button>
      )}
      <Button
        size="icon"
        variant="ghost"
        className="h-6 w-6 text-danger"
        onClick={() => controlMutation.mutate({ id: session.id, action: 'stop' })}
        aria-label="Stop timer"
      >
        <Square className="h-3 w-3" />
      </Button>
    </div>
  )
}

