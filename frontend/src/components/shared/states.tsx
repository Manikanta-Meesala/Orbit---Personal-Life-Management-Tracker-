import type { LucideIcon } from 'lucide-react'
import { AlertCircle, RefreshCw } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

export function OrbitLogo({ className }: { className?: string }) {
  return (
    <div className={cn('flex items-center gap-2.5 select-none shrink-0', className)}>
      <div className="neu-raised flex h-9 w-9 shrink-0 items-center justify-center rounded-full overflow-hidden p-0.5">
        <img
          src="/icons/orbit.svg"
          alt="ORBIT logo"
          className="h-full w-full rounded-full object-cover"
        />
      </div>
      <span className="text-base font-bold tracking-tight text-foreground whitespace-nowrap">
        ORBIT
      </span>
    </div>
  )
}

export function LoadingSkeleton({ rows = 3 }: { rows?: number }) {
  return (
    <div className="space-y-4" role="status" aria-label="Loading">
      {Array.from({ length: rows }).map((_, i) => (
        <div
          key={i}
          className="neu-inset h-20 w-full animate-pulse rounded-card"
        />
      ))}
    </div>
  )
}

export function EmptyState({
  icon: Icon,
  title,
  description,
  actionLabel,
  onAction,
}: {
  icon: LucideIcon
  title: string
  description: string
  actionLabel?: string
  onAction?: () => void
}) {
  return (
    <div className="neu-inset flex flex-col items-center justify-center rounded-card px-6 py-10 text-center">
      <div className="neu-raised mb-4 flex h-12 w-12 items-center justify-center rounded-full text-primary">
        <Icon className="h-5 w-5" />
      </div>
      <h4 className="text-sm font-semibold text-foreground">{title}</h4>
      <p className="mt-1 max-w-sm text-xs text-muted-foreground">{description}</p>
      {actionLabel && onAction && (
        <Button size="sm" variant="outline" className="mt-5" onClick={onAction}>
          {actionLabel}
        </Button>
      )}
    </div>
  )
}

export function ErrorState({
  message,
  onRetry,
}: {
  message: string
  onRetry?: () => void
}) {
  return (
    <div className="neu-card flex flex-col items-center justify-center rounded-card px-6 py-8 text-center">
      <div className="neu-raised mb-3 flex h-11 w-11 items-center justify-center rounded-full text-danger">
        <AlertCircle className="h-5 w-5" />
      </div>
      <p className="text-sm font-semibold text-foreground">Something went wrong</p>
      <p className="mt-1 text-xs text-muted-foreground">{message}</p>
      {onRetry && (
        <Button size="sm" variant="outline" className="mt-5" onClick={onRetry}>
          <RefreshCw className="h-3.5 w-3.5" />
          Retry
        </Button>
      )}
    </div>
  )
}
