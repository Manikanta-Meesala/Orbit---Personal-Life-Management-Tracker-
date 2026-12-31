import * as React from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '@/lib/utils'

const badgeVariants = cva(
  'inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-semibold tracking-tight transition-all',
  {
    variants: {
      variant: {
        default: 'bg-primary/12 text-primary border border-primary/25',
        muted: 'neu-inset text-muted-foreground',
        success: 'neu-green-tint',
        warning: 'bg-danger/10 text-danger border border-danger/25',
        danger: 'bg-danger/10 text-danger border border-danger/25',
      },
    },
    defaultVariants: {
      variant: 'default',
    },
  },
)

export interface BadgeProps
  extends React.HTMLAttributes<HTMLSpanElement>,
    VariantProps<typeof badgeVariants> {}

export function Badge({ className, variant, ...props }: BadgeProps) {
  return <span className={cn(badgeVariants({ variant }), className)} {...props} />
}
