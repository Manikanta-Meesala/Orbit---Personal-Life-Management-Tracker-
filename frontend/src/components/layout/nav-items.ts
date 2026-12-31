import type { LucideIcon } from 'lucide-react'
import {
  Activity,
  BarChart3,
  Calendar,
  CalendarClock,
  CheckSquare,
  Dumbbell,
  Heart,
  Layers,
  LayoutDashboard,
  Map,
  Settings,
  Sun,
  Target,
} from 'lucide-react'

export interface NavItem {
  label: string
  to: string
  icon: LucideIcon
  moduleKey?: string
  mobilePrimary?: boolean
}

export const SIDEBAR_NAV_ITEMS: NavItem[] = [
  { label: 'Dashboard', to: '/', icon: LayoutDashboard, mobilePrimary: true },
  { label: 'Today', to: '/today', icon: Sun, mobilePrimary: true },
  { label: 'Life Areas', to: '/life-areas', icon: Layers, moduleKey: 'life_areas' },
  { label: 'My Goals', to: '/goals', icon: Target, moduleKey: 'goals' },
  { label: 'My Roadmaps', to: '/roadmaps', icon: Map, moduleKey: 'roadmaps', mobilePrimary: true },
  { label: 'All Activities', to: '/activities', icon: Activity, moduleKey: 'activities' },
  { label: 'Timetable', to: '/timetable', icon: CalendarClock, moduleKey: 'timetable', mobilePrimary: true },
  { label: 'Calendar', to: '/calendar', icon: Calendar, moduleKey: 'calendar' },
  { label: 'Fitness', to: '/fitness', icon: Dumbbell, moduleKey: 'fitness' },
  { label: 'Habits', to: '/habits', icon: CheckSquare, moduleKey: 'habits' },
  { label: 'Wellness', to: '/wellness', icon: Heart, moduleKey: 'wellness' },
  { label: 'Progress & Analytics', to: '/analytics', icon: BarChart3, moduleKey: 'analytics' },
  { label: 'Settings', to: '/settings', icon: Settings },
]
