import { useEffect, useMemo, useRef, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { ChevronDown, Globe, LogOut, Menu, Moon, Settings, Sun, X } from 'lucide-react'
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
  const [profileOpen, setProfileOpen] = useState(false)
  const profileMenuRef = useRef<HTMLDivElement>(null)
  const location = useLocation()
  const navigate = useNavigate()

  const userInitials = useMemo(() => {
    const name = user?.fullName?.trim()
    if (!name) return 'U'
    const parts = name.split(/\s+/)
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
    return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase()
  }, [user?.fullName])

  const firstName = useMemo(() => {
    const name = user?.fullName?.trim()
    if (!name) return 'Profile'
    return name.split(/\s+/)[0]
  }, [user?.fullName])

  useEffect(() => {
    setProfileOpen(false)
  }, [location.pathname])

  useEffect(() => {
    if (!profileOpen) return
    const handleClickOutside = (event: MouseEvent) => {
      if (profileMenuRef.current && !profileMenuRef.current.contains(event.target as Node)) {
        setProfileOpen(false)
      }
    }
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setProfileOpen(false)
    }
    document.addEventListener('mousedown', handleClickOutside)
    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('mousedown', handleClickOutside)
      document.removeEventListener('keydown', handleKeyDown)
    }
  }, [profileOpen])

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

  const mobileLeft = useMemo(() => {
    const items = visibleItems.filter((i) => i.mobilePrimary && i.to !== '/today')
    return items.slice(0, 2)
  }, [visibleItems])
  const mobileRight = useMemo(() => {
    const items = visibleItems.filter((i) => i.mobilePrimary && i.to !== '/today')
    return items.slice(2, 3)
  }, [visibleItems])
  const mobileCenter = useMemo(
    () => visibleItems.find((i) => i.to === '/today') ?? visibleItems[0],
    [visibleItems],
  )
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
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between px-4 lg:px-8 pt-2">
          <div className="neu-card flex w-full items-center justify-between rounded-full px-4 sm:px-5 py-2">
            <div className="flex items-center gap-3 min-w-0">
              <div className="lg:hidden">
                <OrbitLogo />
              </div>
              <h1 className="hidden lg:block text-sm font-semibold tracking-tight text-foreground truncate">
                {currentItem?.label ?? 'ORBIT'}
              </h1>
            </div>
            <div className="flex items-center gap-2 sm:gap-2.5">
              <InstallAppButton compact />
              <ActiveTimerBar />
              <div className="lg:hidden">
                <SyncStatusBadge />
              </div>

              {/* Theme Toggle Pill */}
              <Button
                variant="outline"
                size="icon"
                className="h-9 w-9 shrink-0 rounded-full"
                onClick={() => void toggleQuickTheme()}
                aria-label={resolvedTheme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
                title={resolvedTheme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
              >
                {resolvedTheme === 'dark' ? (
                  <Sun className="h-4 w-4 text-amber-400" />
                ) : (
                  <Moon className="h-4 w-4 text-primary" />
                )}
              </Button>

              {/* Profile Pill & Dropdown */}
              <div className="relative" ref={profileMenuRef}>
                <button
                  type="button"
                  onClick={() => setProfileOpen((open) => !open)}
                  aria-haspopup="menu"
                  aria-expanded={profileOpen}
                  aria-label="Open profile menu"
                  className="neu-inset flex items-center gap-2 rounded-full pl-1 pr-2.5 py-1 text-xs font-semibold text-foreground transition-all hover:opacity-90 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary/50"
                >
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-primary/15 text-[11px] font-bold text-primary">
                    {userInitials}
                  </span>
                  <span className="hidden sm:inline-block max-w-[110px] truncate">
                    {firstName}
                  </span>
                  <ChevronDown
                    className={cn(
                      'hidden sm:inline-block h-3.5 w-3.5 text-muted-foreground transition-transform duration-150',
                      profileOpen && 'rotate-180',
                    )}
                  />
                </button>

                {profileOpen && (
                  <div
                    role="menu"
                    className="neu-float absolute right-0 mt-2.5 w-64 rounded-[22px] p-2.5 z-50"
                  >
                    <div className="flex items-center gap-3 rounded-[16px] px-3 py-2.5 neu-inset mb-2">
                      <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary/15 text-xs font-bold text-primary">
                        {userInitials}
                      </span>
                      <div className="min-w-0">
                        <p className="truncate text-xs font-semibold text-foreground">
                          {user?.fullName ?? 'ORBIT User'}
                        </p>
                        <p className="truncate text-[11px] text-muted-foreground">
                          {user?.email ?? ''}
                        </p>
                        <p className="mt-0.5 flex items-center gap-1 text-[10px] text-muted-foreground tabular-nums">
                          <Globe className="h-3 w-3 shrink-0" />
                          <span className="truncate">{user?.preferences?.timezone ?? 'Asia/Kolkata'}</span>
                        </p>
                      </div>
                    </div>

                    <div className="space-y-1">
                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => {
                          setProfileOpen(false)
                          navigate('/settings')
                        }}
                        className="flex w-full items-center gap-2.5 rounded-full px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-white/40 dark:hover:bg-white/10"
                      >
                        <Settings className="h-4 w-4 text-muted-foreground" />
                        Profile &amp; Settings
                      </button>

                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => void toggleQuickTheme()}
                        className="flex w-full items-center justify-between rounded-full px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-white/40 dark:hover:bg-white/10"
                      >
                        <span className="flex items-center gap-2.5">
                          {resolvedTheme === 'dark' ? (
                            <Sun className="h-4 w-4 text-amber-400" />
                          ) : (
                            <Moon className="h-4 w-4 text-primary" />
                          )}
                          Theme
                        </span>
                        <span className="rounded-full bg-primary/10 px-2 py-0.5 text-[10px] font-semibold text-primary">
                          {resolvedTheme === 'dark' ? 'Dark' : 'Light'}
                        </span>
                      </button>

                      <div className="my-1 border-t border-border/50" />

                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => {
                          setProfileOpen(false)
                          void logout()
                        }}
                        className="flex w-full items-center gap-2.5 rounded-full px-3 py-2 text-xs font-medium text-danger transition-colors hover:bg-danger/10"
                      >
                        <LogOut className="h-4 w-4" />
                        Sign out
                      </button>
                    </div>
                  </div>
                )}
              </div>
            </div>
          </div>
        </header>

        <main className="flex-1 px-4 py-6 pb-28 lg:px-8 lg:py-7 lg:pb-10 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>

      {/* Mobile Floating Smooth Dock — no pill background on active tabs */}
      <nav
        className="lg:hidden fixed bottom-3 inset-x-3.5 z-30 safe-bottom pointer-events-none"
        aria-label="Mobile navigation"
      >
        <div className="orbit-mobile-dock pointer-events-auto mx-auto max-w-md rounded-full px-3 h-[70px] grid grid-cols-5 items-center">
          {/* Left 2 items */}
          {mobileLeft.map((item) => {
            const Icon = item.icon
            const shortLabel =
              item.to === '/' ? 'Home' : item.label.replace('My ', '')
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === '/'}
                className="group flex flex-col items-center justify-center gap-1 py-2 select-none transition-transform duration-200 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-90"
              >
                {({ isActive }) => (
                  <>
                    <Icon
                      strokeWidth={isActive ? 2.4 : 1.9}
                      className={cn(
                        'h-[22px] w-[22px] transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]',
                        isActive
                          ? 'text-primary -translate-y-0.5 scale-110'
                          : 'text-muted-foreground group-hover:text-foreground',
                      )}
                    />
                    <span
                      className={cn(
                        'text-[10px] leading-none truncate max-w-[60px] transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]',
                        isActive
                          ? 'font-semibold text-primary'
                          : 'font-medium text-muted-foreground',
                      )}
                    >
                      {shortLabel}
                    </span>
                  </>
                )}
              </NavLink>
            )
          })}

          {/* Center Glowing Circular Action Button (Today) */}
          {mobileCenter && (() => {
            const CenterIcon = mobileCenter.icon
            return (
              <div className="flex items-center justify-center">
                <NavLink
                  to={mobileCenter.to}
                  aria-label={mobileCenter.label}
                  title={mobileCenter.label}
                  className={({ isActive }) =>
                    cn(
                      'orbit-dock-orb flex h-[54px] w-[54px] items-center justify-center rounded-full transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-90',
                      isActive ? 'scale-105' : 'hover:scale-105',
                    )
                  }
                >
                  <CenterIcon className="h-6 w-6" strokeWidth={2.2} />
                </NavLink>
              </div>
            )
          })()}

          {/* Right item (Timetable) */}
          {mobileRight.map((item) => {
            const Icon = item.icon
            const shortLabel = item.label.replace('My ', '')
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === '/'}
                className="group flex flex-col items-center justify-center gap-1 py-2 select-none transition-transform duration-200 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-90"
              >
                {({ isActive }) => (
                  <>
                    <Icon
                      strokeWidth={isActive ? 2.4 : 1.9}
                      className={cn(
                        'h-[22px] w-[22px] transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]',
                        isActive
                          ? 'text-primary -translate-y-0.5 scale-110'
                          : 'text-muted-foreground group-hover:text-foreground',
                      )}
                    />
                    <span
                      className={cn(
                        'text-[10px] leading-none truncate max-w-[60px] transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]',
                        isActive
                          ? 'font-semibold text-primary'
                          : 'font-medium text-muted-foreground',
                      )}
                    >
                      {shortLabel}
                    </span>
                  </>
                )}
              </NavLink>
            )
          })}

          {/* More Menu Button */}
          <button
            type="button"
            onClick={() => setMoreOpen(true)}
            className="group flex flex-col items-center justify-center gap-1 py-2 select-none transition-transform duration-200 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-90"
          >
            <Menu
              strokeWidth={moreOpen ? 2.4 : 1.9}
              className={cn(
                'h-[22px] w-[22px] transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]',
                moreOpen
                  ? 'text-primary -translate-y-0.5 scale-110'
                  : 'text-muted-foreground group-hover:text-foreground',
              )}
            />
            <span
              className={cn(
                'text-[10px] leading-none transition-all duration-300',
                moreOpen ? 'font-semibold text-primary' : 'font-medium text-muted-foreground',
              )}
            >
              More
            </span>
          </button>
        </div>
      </nav>

      {/* Mobile More Drawer */}
      {moreOpen && (
        <div
          className="lg:hidden fixed inset-0 z-40 flex flex-col justify-end bg-slate-900/25 backdrop-blur-[3px] orbit-fade-enter"
          onClick={() => setMoreOpen(false)}
        >
          <div
            className="neu-float orbit-sheet-enter rounded-t-[28px] p-5 max-h-[75vh] overflow-y-auto safe-bottom"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mx-auto mb-3 h-1 w-10 rounded-full bg-muted-foreground/30" />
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
