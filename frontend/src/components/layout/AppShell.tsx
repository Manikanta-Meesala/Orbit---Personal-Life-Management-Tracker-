import { useMemo, useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { LogOut, Menu, Moon, Sun, X } from 'lucide-react'
import { SIDEBAR_NAV_ITEMS } from '@/components/layout/nav-items'
import { SyncStatusBadge } from '@/components/layout/SyncStatusBadge'
import { OrbitLogo } from '@/components/shared/states'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/contexts/AuthContext'
import { useTheme } from '@/contexts/ThemeContext'
import { ActiveTimerBar } from '@/features/timer/ActiveTimerBar'
import { cn } from '@/lib/utils'

export function AppShell() {
  const { user, logout } = useAuth()
  const { resolvedTheme, setThemeMode } = useTheme()
  const [moreOpen, setMoreOpen] = useState(false)
  const location = useLocation()

  const enabledModules = useMemo(() => {
    const map = new Map<string, boolean>()
    user?.modules?.forEach((m) => map.set(m.moduleKey, m.enabled))
    return map
  }, [user?.modules])

  const visibleItems = useMemo(
    () =>
      SIDEBAR_NAV_ITEMS.filter((item) => {
        if (!item.moduleKey) return true
        return enabledModules.get(item.moduleKey) !== false
      }),
    [enabledModules],
  )

  const mobilePrimary = visibleItems.filter((i) => i.mobilePrimary)
  const currentItem = SIDEBAR_NAV_ITEMS.find((i) =>
    i.to === '/' ? location.pathname === '/' : location.pathname.startsWith(i.to),
  )

  const toggleQuickTheme = () => {
    setThemeMode(resolvedTheme === 'dark' ? 'LIGHT' : 'DARK')
  }

  return (
    <div className="min-h-screen bg-background text-foreground flex">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:flex lg:w-60 lg:flex-col lg:fixed lg:inset-y-0 border-r border-border bg-surface">
        <div className="flex h-14 items-center justify-between px-4 border-b border-border">
          <OrbitLogo />
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-3 space-y-0.5" aria-label="Primary navigation">
          {visibleItems.map((item) => {
            const Icon = item.icon
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === '/'}
                className={({ isActive }) =>
                  cn(
                    'flex items-center gap-2.5 rounded-control px-3 py-2 text-sm font-medium transition-colors',
                    isActive
                      ? 'bg-primary/10 text-primary'
                      : 'text-muted-foreground hover:bg-surface-muted hover:text-foreground',
                  )
                }
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span className="truncate">{item.label}</span>
              </NavLink>
            )
          })}
        </nav>

        <div className="border-t border-border p-3 space-y-2">
          <div className="flex items-center justify-between px-2">
            <SyncStatusBadge />
            <Button
              variant="ghost"
              size="icon"
              className="h-7 w-7"
              onClick={toggleQuickTheme}
              aria-label="Toggle theme"
            >
              {resolvedTheme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
          </div>
          <div className="flex items-center justify-between rounded-control bg-surface-muted px-2.5 py-2">
            <div className="min-w-0">
              <p className="truncate text-xs font-medium text-foreground">{user?.fullName}</p>
              <p className="truncate text-[11px] text-muted-foreground">{user?.email}</p>
            </div>
            <Button
              variant="ghost"
              size="icon"
              className="h-7 w-7 shrink-0 text-muted-foreground hover:text-danger"
              onClick={() => void logout()}
              aria-label="Sign out"
            >
              <LogOut className="h-3.5 w-3.5" />
            </Button>
          </div>
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0 lg:pl-60">
        {/* Top Bar (Mobile + Compact Desktop header) */}
        <header className="sticky top-0 z-20 flex h-14 items-center justify-between border-b border-border bg-surface/90 backdrop-blur px-4 lg:px-6">
          <div className="flex items-center gap-3 min-w-0">
            <div className="lg:hidden">
              <OrbitLogo />
            </div>
            <h1 className="hidden lg:block text-sm font-semibold text-foreground truncate">
              {currentItem?.label ?? 'ORBIT'}
            </h1>
          </div>
          <div className="flex items-center gap-2">
            <ActiveTimerBar />
            <div className="lg:hidden">
              <SyncStatusBadge />
            </div>
            <Button
              variant="ghost"
              size="icon"
              className="h-8 w-8 lg:hidden"
              onClick={toggleQuickTheme}
              aria-label="Toggle theme"
            >
              {resolvedTheme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
            <span className="hidden sm:inline-block text-xs text-muted-foreground tabular-nums">
              {user?.preferences?.timezone ?? 'Asia/Kolkata'}
            </span>
          </div>
        </header>

        <main className="flex-1 px-4 py-5 pb-24 lg:px-8 lg:py-6 lg:pb-8 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>

      {/* Mobile Bottom Navigation */}
      <nav
        className="lg:hidden fixed bottom-0 inset-x-0 z-30 border-t border-border bg-surface/95 backdrop-blur safe-bottom"
        aria-label="Mobile navigation"
      >
        <div className="grid grid-cols-5 h-16">
          {mobilePrimary.slice(0, 4).map((item) => {
            const Icon = item.icon
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === '/'}
                className={({ isActive }) =>
                  cn(
                    'flex flex-col items-center justify-center gap-1 text-[10px] font-medium transition-colors',
                    isActive ? 'text-primary' : 'text-muted-foreground',
                  )
                }
              >
                <Icon className="h-5 w-5" />
                <span className="truncate max-w-[64px]">
                  {item.label.replace('My ', '')}
                </span>
              </NavLink>
            )
          })}
          <button
            type="button"
            onClick={() => setMoreOpen(true)}
            className="flex flex-col items-center justify-center gap-1 text-[10px] font-medium text-muted-foreground"
          >
            <Menu className="h-5 w-5" />
            <span>More</span>
          </button>
        </div>
      </nav>

      {/* Mobile More Drawer */}
      {moreOpen && (
        <div className="lg:hidden fixed inset-0 z-40 flex flex-col justify-end bg-black/50 backdrop-blur-[1px]">
          <div className="rounded-t-2xl border-t border-border bg-surface p-4 max-h-[75vh] overflow-y-auto safe-bottom">
            <div className="flex items-center justify-between mb-3 pb-2 border-b border-border">
              <span className="text-sm font-semibold">All Modules</span>
              <Button variant="ghost" size="icon" onClick={() => setMoreOpen(false)} aria-label="Close menu">
                <X className="h-4 w-4" />
              </Button>
            </div>
            <div className="grid grid-cols-2 gap-2">
              {visibleItems.map((item) => {
                const Icon = item.icon
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.to === '/'}
                    onClick={() => setMoreOpen(false)}
                    className={({ isActive }) =>
                      cn(
                        'flex items-center gap-2.5 rounded-control border border-border px-3 py-2.5 text-sm font-medium',
                        isActive ? 'bg-primary/10 text-primary border-primary/30' : 'text-foreground',
                      )
                    }
                  >
                    <Icon className="h-4 w-4 shrink-0" />
                    <span className="truncate">{item.label}</span>
                  </NavLink>
                )
              })}
            </div>
            <div className="mt-4 pt-3 border-t border-border flex items-center justify-between">
              <div className="min-w-0">
                <p className="truncate text-xs font-medium">{user?.fullName}</p>
                <p className="truncate text-[11px] text-muted-foreground">{user?.email}</p>
              </div>
              <Button variant="outline" size="sm" onClick={() => void logout()}>
                <LogOut className="h-3.5 w-3.5" />
                Sign out
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

