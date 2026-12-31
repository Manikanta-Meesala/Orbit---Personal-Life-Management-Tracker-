import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { Check, Lightbulb, RefreshCw, X } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { apiRequest } from '@/lib/api-client'

interface Recommendation {
  id: string
  category: string
  suggestedAction: string
  reason: string
  priority: string
  suggestedTime: string | null
  estimatedMinutes: number
  status: string
}

export function RecommendationsCard() {
  const queryClient = useQueryClient()

  const { data: recs = [], isLoading } = useQuery({
    queryKey: ['recommendations'],
    queryFn: () => apiRequest<Recommendation[]>('/recommendations?status=PENDING'),
  })

  const refresh = useMutation({
    mutationFn: () => apiRequest<Recommendation[]>('/recommendations/refresh', { method: 'POST' }),
    onSuccess: (list) => {
      queryClient.setQueryData(['recommendations'], list)
      toast.success(`Analyzed live data (${list.length} recommendation(s))`)
    },
  })

  const decide = useMutation({
    mutationFn: ({ id, action }: { id: string; action: 'accept' | 'reject' }) =>
      apiRequest(`/recommendations/${id}/${action}`, { method: 'POST' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['recommendations'] })
    },
  })

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between">
        <div>
          <CardTitle className="flex items-center gap-2">
            <Lightbulb className="h-4 w-4 text-warning" />
            Smart Recommendations
          </CardTitle>
          <CardDescription>Rule-based insights from real DB records — never edits your schedule automatically.</CardDescription>
        </div>
        <Button size="sm" variant="outline" onClick={() => refresh.mutate()} disabled={refresh.isPending}>
          <RefreshCw className={`h-3.5 w-3.5 ${refresh.isPending ? 'animate-spin' : ''}`} />
          Analyze
        </Button>
      </CardHeader>
      <CardContent className="space-y-2.5">
        {isLoading ? (
          <p className="text-xs text-muted-foreground">Loading insights...</p>
        ) : recs.length === 0 ? (
          <p className="text-xs text-muted-foreground">
            Click <strong>Analyze</strong> to scan goals, revisions, roadmaps, and workload.
          </p>
        ) : (
          recs.map((r) => (
            <div key={r.id} className="rounded-control border border-border p-3 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
              <div className="space-y-0.5 min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="text-sm font-medium">{r.suggestedAction}</span>
                  <Badge variant={r.priority === 'CRITICAL' ? 'danger' : r.priority === 'HIGH' ? 'warning' : 'muted'}>
                    {r.priority}
                  </Badge>
                </div>
                <p className="text-xs text-muted-foreground">
                  {r.reason} {r.suggestedTime ? `· Suggested: ${r.suggestedTime} (${r.estimatedMinutes}m)` : ''}
                </p>
              </div>
              <div className="flex gap-1.5 shrink-0">
                <Button size="sm" variant="outline" onClick={() => decide.mutate({ id: r.id, action: 'accept' })}>
                  <Check className="h-3.5 w-3.5 text-success" />
                  Accept
                </Button>
                <Button size="icon" variant="ghost" className="h-8 w-8" onClick={() => decide.mutate({ id: r.id, action: 'reject' })} aria-label="Dismiss">
                  <X className="h-3.5 w-3.5" />
                </Button>
              </div>
            </div>
          ))
        )}
      </CardContent>
    </Card>
  )
}

