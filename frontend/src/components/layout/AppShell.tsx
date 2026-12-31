import { useMemo, useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { LogOut, Menu, Moon, Sun, X } from 'lucide-react'
import { InstallAppButton } from '@/components/layout/InstallAppButton'
import { SIDEBAR_NAV_ITEMS } from '@/components/layout/nav-items'
import { SyncStatusBadge } from '@/components/layout/SyncStatusBadge'
import { OrbitLogo } from '@/components/shared/states'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/contexts/AuthContext'
import { useTheme } from '@/contexts/ThemeContext'
import { ActiveTimerBar } from '@/features/timer/ActiveTimerBar'
import { apiRequest } from '@/lib/api-client'
import { cn } from '@/lib/utils'

export function AppShell() {
  const { user, logout, refreshProfile } = useAuth()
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

  const toggleQuickTheme = async () => {
    const nextMode = resolvedTheme === 'dark' ? 'LIGHT' : 'DARK'
    // Apply immediately in UI + localStorage
    setThemeMode(nextMode)
    // Persist to PostgreSQL so page reloads never revert your choice
    if (user?.preferences) {
      try {
        await apiRequest('/users/preferences', {
          method: 'PUT',
          body: {
            ...user.preferences,
            themeMode: nextMode,
          },
        })
        await refreshProfile()
      } catch {
        // Keep local theme applied even if offline
      }
    }
  }

  return (
    <div className="min-h-screen bg-background text-foreground flex">
      {/* Desktop Tactile Sidebar */}
      <aside className="neu-sidebar hidden lg:flex lg:w-64 lg:flex-col lg:fixed lg:inset-y-0 z-20">
        <div className="flex h-16 items-center justify-between px-5">
          <OrbitLogo />
        </div>

        <nav className="flex-1 overflow-y-auto px-3.5 py-2 space-y-1.5" aria-label="Primary navigation">
          {visibleItems.map((item) => {
            const Icon = item.icon
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === '/'}
                className={({ isActive }) =>
                  cn(
                    'flex items-center gap-3 rounded-full px-4 py-2.5 text-sm font-medium transition-all duration-150',
                    isActive
                      ? 'neu-nav-active font-semibold'
                      : 'text-muted-foreground hover:text-foreground hover:bg-white/30 dark:hover:bg-white/5',
                  )
                }
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span className="truncate">{item.label}</span>
              </NavLink>
            )
          })}
        </nav>

        <div className="p-4 space-y-3">
          <div className="flex items-center justify-between px-1">
            <SyncStatusBadge />
            <Button
              variant="outline"
              size="icon"
              className="h-8 w-8"
              onClick={toggleQuickTheme}
              aria-label="Toggle theme"
            >
              {resolvedTheme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
          </div>
          <div className="neu-inset flex items-center justify-between rounded-[18px] px-3.5 py-2.5">
            <div className="min-w-0 pr-2">
              <p className="truncate text-xs font-semibold text-foreground">{user?.fullName}</p>
              <p className="truncate text-[11px] text-muted-foreground">{user?.email}</p>
            </div>
            <Button
              variant="outline"
              size="icon"
              className="h-8 w-8 shrink-0 text-muted-foreground hover:text-danger"
              onClick={() => void logout()}
              aria-label="Sign out"
            >
              <LogOut className="h-3.5 w-3.5" />
            </Button>
          </div>
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0 lg:pl-64">
        {/* Top Bar */}
        <header className="sticky top-0 z-10 flex h-16 items-center justify-between px-4 lg:px-8 pt-2">
          <div className="neu-card flex w-full items-center justify-between rounded-full px-5 py-2.5">
            <div className="flex items-center gap-3 min-w-0">
              <div className="lg:hidden">
                <OrbitLogo />
              </div>
              <h1 className="hidden lg:block text-sm font-semibold tracking-tight text-foreground truncate">
                {currentItem?.label ?? 'ORBIT'}
              </h1>
            </div>
            <div className="flex items-center gap-2.5">
              <InstallAppButton compact />
              <ActiveTimerBar />
              <div className="lg:hidden">
                <SyncStatusBadge />
              </div>
              <Button
                variant="outline"
                size="icon"
                className="h-8 w-8 lg:hidden"
                onClick={toggleQuickTheme}
                aria-label="Toggle theme"
              >
                {resolvedTheme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              </Button>
              <span className="hidden sm:inline-block neu-inset rounded-full px-3 py-1 text-[11px] font-medium text-muted-foreground tabular-nums">
                {user?.preferences?.timezone ?? 'Asia/Kolkata'}
              </span>
            </div>
          </div>
        </header>

        <main className="flex-1 px-4 py-6 pb-28 lg:px-8 lg:py-7 lg:pb-10 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>

      {/* Mobile Bottom Navigation */}
      <nav
        className="lg:hidden fixed bottom-3 inset-x-3 z-30 neu-float rounded-full safe-bottom"
        aria-label="Mobile navigation"
      >
        <div className="grid grid-cols-5 h-16 px-2">
          {mobilePrimary.slice(0, 4).map((item) => {
            const Icon = item.icon
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === '/'}
                className={({ isActive }) =>
                  cn(
                    'flex flex-col items-center justify-center gap-1 rounded-full my-1.5 text-[10px] font-semibold transition-all',
                    isActive ? 'neu-nav-active' : 'text-muted-foreground',
                  )
                }
              >
                <Icon className="h-4 w-4" />
                <span className="truncate max-w-[58px]">
                  {item.label.replace('My ', '')}
                </span>
              </NavLink>
            )
          })}
          <button
            type="button"
            onClick={() => setMoreOpen(true)}
            className="flex flex-col items-center justify-center gap-1 text-[10px] font-semibold text-muted-foreground"
          >
            <Menu className="h-4 w-4" />
            <span>More</span>
          </button>
        </div>
      </nav>

      {/* Mobile More Drawer */}
      {moreOpen && (
        <div className="lg:hidden fixed inset-0 z-40 flex flex-col justify-end bg-slate-900/25 backdrop-blur-[3px]">
          <div className="neu-float rounded-t-[28px] p-5 max-h-[75vh] overflow-y-auto safe-bottom">
            <div className="flex items-center justify-between mb-4 pb-3 border-b border-border/60">
              <span className="text-sm font-semibold">All Modules</span>
              <Button variant="outline" size="icon" className="h-8 w-8" onClick={() => setMoreOpen(false)} aria-label="Close menu">
                <X className="h-4 w-4" />
              </Button>
            </div>
            <div className="grid grid-cols-2 gap-3">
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
                        'flex items-center gap-2.5 rounded-full px-4 py-3 text-xs font-semibold transition-all',
                        isActive ? 'neu-nav-active' : 'neu-raised text-foreground',
                      )
                    }
                  >
                    <Icon className="h-4 w-4 shrink-0" />
                    <span className="truncate">{item.label}</span>
                  </NavLink>
                )
              })}
            </div>
            <div className="mt-5 pt-3 border-t border-border/60 flex items-center justify-between">
              <div className="min-w-0">
                <p className="truncate text-xs font-semibold">{user?.fullName}</p>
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
