import type { LucideIcon } from 'lucide-react'
import { EmptyState } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'

export function ModulePlaceholderPage({
  title,
  milestone,
  description,
  icon,
}: {
  title: string
  milestone: string
  description: string
  icon: LucideIcon
}) {
  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <h2 className="text-2xl font-semibold tracking-tight">{title}</h2>
        <Badge variant="default">{milestone}</Badge>
      </div>
      <EmptyState icon={icon} title={`${title} is scheduled for ${milestone}`} description={description} />
    </div>
  )
}

