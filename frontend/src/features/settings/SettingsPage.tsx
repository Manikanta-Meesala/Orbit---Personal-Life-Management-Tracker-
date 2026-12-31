import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { Download, Loader2, LogOut, Save } from 'lucide-react'
import { InstallAppButton } from '@/components/layout/InstallAppButton'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { useAuth } from '@/contexts/AuthContext'
import { useTheme } from '@/contexts/ThemeContext'
import { apiRequest } from '@/lib/api-client'
import { COMMON_TIMEZONES } from '@/lib/time'
import type { ClockFormat, ThemeMode, UserPreferences } from '@/types/api'

const preferencesSchema = z.object({
  fullName: z.string().min(2).max(120),
  timezone: z.string().min(1),
  dateFormat: z.string().min(1).max(32),
  clockFormat: z.enum(['12H', '24H']),
  themeMode: z.enum(['LIGHT', 'DARK', 'SYSTEM']),
  accentColor: z.string().min(1),
  defaultStudyMinutes: z.coerce.number().int().min(10).max(240),
  defaultBreakMinutes: z.coerce.number().int().min(5).max(60),
  dailyStartTime: z.string().min(4),
  dailyEndTime: z.string().min(4),
  weeklyRestDays: z.string().max(64),
  notificationsEnabled: z.boolean(),
  aiProcessingConsent: z.boolean(),
})

type PreferencesFormValues = z.infer<typeof preferencesSchema>

const MODULE_LABELS: Record<string, string> = {
  life_areas: 'Life Areas',
  goals: 'Goals Management',
  roadmaps: 'Learning Roadmaps',
  activities: 'Unified Activities',
  timetable: 'Daily Timetable',
  calendar: 'Calendar',
  fitness: 'Fitness & Bodybuilding',
  sleep: 'Sleep & Recovery',
  habits: 'Habit Tracker',
  wellness: 'Meditation & Wellness',
  spiritual: 'Spiritual Activities (Optional)',
  english_reading: 'English & Reading',
  revision: 'Revision & Practice',
  analytics: 'Analytics & Reports',
}

function normalizeTime(value: string): string {
  return value.length === 5 ? `${value}:00` : value
}

export function SettingsPage() {
  const { user, refreshProfile, logout } = useAuth()
  const { setThemeMode } = useTheme()
  const [savingModules, setSavingModules] = useState(false)
  const [exporting, setExporting] = useState(false)

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<PreferencesFormValues>({
    resolver: zodResolver(preferencesSchema),
    defaultValues: {
      fullName: user?.fullName ?? '',
      timezone: user?.preferences?.timezone ?? 'Asia/Kolkata',
      dateFormat: user?.preferences?.dateFormat ?? 'DD MMM YYYY',
      clockFormat: (user?.preferences?.clockFormat ?? '12H') as ClockFormat,
      themeMode: (user?.preferences?.themeMode ?? 'SYSTEM') as ThemeMode,
      accentColor: user?.preferences?.accentColor ?? 'indigo',
      defaultStudyMinutes: user?.preferences?.defaultStudyMinutes ?? 50,
      defaultBreakMinutes: user?.preferences?.defaultBreakMinutes ?? 10,
      dailyStartTime: (user?.preferences?.dailyStartTime ?? '06:00').slice(0, 5),
      dailyEndTime: (user?.preferences?.dailyEndTime ?? '23:00').slice(0, 5),
      weeklyRestDays: user?.preferences?.weeklyRestDays ?? 'SUNDAY',
      notificationsEnabled: user?.preferences?.notificationsEnabled ?? false,
      aiProcessingConsent: user?.preferences?.aiProcessingConsent ?? false,
    },
  })

  useEffect(() => {
    if (!user) return
    reset({
      fullName: user.fullName,
      timezone: user.preferences.timezone,
      dateFormat: user.preferences.dateFormat,
      clockFormat: user.preferences.clockFormat,
      themeMode: user.preferences.themeMode,
      accentColor: user.preferences.accentColor,
      defaultStudyMinutes: user.preferences.defaultStudyMinutes,
      defaultBreakMinutes: user.preferences.defaultBreakMinutes,
      dailyStartTime: user.preferences.dailyStartTime.slice(0, 5),
      dailyEndTime: user.preferences.dailyEndTime.slice(0, 5),
      weeklyRestDays: user.preferences.weeklyRestDays,
      notificationsEnabled: user.preferences.notificationsEnabled,
      aiProcessingConsent: user.preferences.aiProcessingConsent,
    })
  }, [user, reset])

  const onSave = async (values: PreferencesFormValues) => {
    try {
      await apiRequest('/users/profile', {
        method: 'PUT',
        body: { fullName: values.fullName },
      })
      const prefs = await apiRequest<UserPreferences>('/users/preferences', {
        method: 'PUT',
        body: {
          timezone: values.timezone,
          dateFormat: values.dateFormat,
          clockFormat: values.clockFormat,
          themeMode: values.themeMode,
          accentColor: values.accentColor,
          defaultStudyMinutes: values.defaultStudyMinutes,
          defaultBreakMinutes: values.defaultBreakMinutes,
          dailyStartTime: normalizeTime(values.dailyStartTime),
          dailyEndTime: normalizeTime(values.dailyEndTime),
          weeklyRestDays: values.weeklyRestDays,
          notificationsEnabled: values.notificationsEnabled,
          aiProcessingConsent: values.aiProcessingConsent,
        },
      })
      setThemeMode(prefs.themeMode)
      await refreshProfile()
      toast.success('Settings saved to database')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to save settings')
    }
  }

  const toggleModule = async (moduleKey: string, currentEnabled: boolean) => {
    setSavingModules(true)
    try {
      await apiRequest('/users/modules', {
        method: 'PUT',
        body: { modules: { [moduleKey]: !currentEnabled } },
      })
      await refreshProfile()
      toast.success(
        `${MODULE_LABELS[moduleKey] ?? moduleKey} ${!currentEnabled ? 'enabled' : 'disabled'}`,
      )
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not update module setting')
    } finally {
      setSavingModules(false)
    }
  }

  const handleExport = async () => {
    setExporting(true)
    try {
      const payload = await apiRequest<Record<string, unknown>>('/users/export')
      const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' })
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `orbit-backup-${new Date().toISOString().slice(0, 10)}.json`
      link.click()
      URL.revokeObjectURL(url)
      toast.success('Backup JSON exported')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to export data')
    } finally {
      setExporting(false)
    }
  }

  return (
    <div className="space-y-6 max-w-4xl">
      <div>
        <h2 className="text-2xl font-semibold tracking-tight">Settings &amp; Personalization</h2>
        <p className="mt-1 text-xs text-muted-foreground">
          Configure your timezone, schedule defaults, theme, optional modules, and data export.
        </p>
      </div>

      <form onSubmit={handleSubmit(onSave)} className="space-y-5">
        <Card>
          <CardHeader>
            <CardTitle>Profile &amp; Display</CardTitle>
            <CardDescription>Stored securely in PostgreSQL and synced across devices.</CardDescription>
          </CardHeader>
          <CardContent className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <Label htmlFor="fullName">Full name</Label>
              <Input id="fullName" {...register('fullName')} />
              {errors.fullName && <p className="text-xs text-danger">{errors.fullName.message}</p>}
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="email-readonly">Email</Label>
              <Input id="email-readonly" value={user?.email ?? ''} disabled />
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="timezone">Timezone</Label>
              <select
                id="timezone"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                {...register('timezone')}
              >
                {COMMON_TIMEZONES.map((tz) => (
                  <option key={tz} value={tz}>
                    {tz}
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="clockFormat">Clock format</Label>
              <select
                id="clockFormat"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                {...register('clockFormat')}
              >
                <option value="12H">12-hour (AM/PM)</option>
                <option value="24H">24-hour</option>
              </select>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="themeMode">Theme</Label>
              <select
                id="themeMode"
                className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm"
                {...register('themeMode')}
              >
                <option value="SYSTEM">System default</option>
                <option value="LIGHT">Light</option>
                <option value="DARK">Dark</option>
              </select>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="dateFormat">Date format</Label>
              <Input id="dateFormat" {...register('dateFormat')} />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Daily Planning Defaults</CardTitle>
            <CardDescription>Used as starting constraints when generating timetables.</CardDescription>
          </CardHeader>
          <CardContent className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <Label htmlFor="defaultStudyMinutes">Default study session (minutes)</Label>
              <Input id="defaultStudyMinutes" type="number" {...register('defaultStudyMinutes')} />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="defaultBreakMinutes">Default break duration (minutes)</Label>
              <Input id="defaultBreakMinutes" type="number" {...register('defaultBreakMinutes')} />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="dailyStartTime">Day start time</Label>
              <Input id="dailyStartTime" type="time" {...register('dailyStartTime')} />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="dailyEndTime">Day end time</Label>
              <Input id="dailyEndTime" type="time" {...register('dailyEndTime')} />
            </div>
            <div className="space-y-1.5 sm:col-span-2">
              <Label htmlFor="weeklyRestDays">Weekly rest days</Label>
              <Input id="weeklyRestDays" placeholder="SUNDAY" {...register('weeklyRestDays')} />
            </div>
            <label className="flex items-center gap-2.5 text-xs text-foreground sm:col-span-2">
              <input
                type="checkbox"
                className="h-4 w-4 rounded border-border accent-primary"
                {...register('aiProcessingConsent')}
              />
              Allow optional AI processing for roadmap extraction (disabled by default; core app needs no AI)
            </label>
          </CardContent>
        </Card>

        <div className="flex justify-end">
          <Button type="submit" disabled={isSubmitting}>
            {isSubmitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            Save preferences
          </Button>
        </div>
      </form>

      {/* Modular Toggle Panel */}
      <Card>
        <CardHeader>
          <CardTitle>Modules</CardTitle>
          <CardDescription>
            Enable or disable modules anytime — including disabling the optional Spiritual tracker completely.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {user?.modules.map((mod) => (
              <div
                key={mod.moduleKey}
                className="flex items-center justify-between rounded-control border border-border px-3 py-2.5"
              >
                <div className="flex items-center gap-2 min-w-0">
                  <span className="truncate text-sm font-medium">
                    {MODULE_LABELS[mod.moduleKey] ?? mod.moduleKey}
                  </span>
                  {mod.moduleKey === 'spiritual' && <Badge variant="muted">Optional</Badge>}
                </div>
                <button
                  type="button"
                  disabled={savingModules}
                  onClick={() => void toggleModule(mod.moduleKey, mod.enabled)}
                  className={`relative inline-flex h-7 w-12 shrink-0 cursor-pointer items-center rounded-full transition-all ${
                    mod.enabled ? 'glass-toggle-track-on' : 'glass-toggle-track'
                  }`}
                  aria-pressed={mod.enabled}
                  aria-label={`Toggle ${mod.moduleKey}`}
                >
                  <span
                    className={`inline-block h-5 w-5 transform rounded-full shadow-md transition-transform ${
                      mod.enabled
                        ? 'translate-x-6 bg-sky-400/90 border border-white/80'
                        : 'translate-x-1 bg-white/90 border border-white'
                    }`}
                  />
                </button>
              </div>
            ))}
          </div>
        </CardContent>
      </Card>

      {/* Data Export & Account */}
      <Card>
        <CardHeader>
          <CardTitle>Data Backup &amp; Session</CardTitle>
          <CardDescription>Export your personal data as JSON anytime or sign out safely.</CardDescription>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-3">
          <InstallAppButton />
          <Button variant="outline" onClick={() => void handleExport()} disabled={exporting}>
            {exporting ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Download className="h-4 w-4" />
            )}
            Export JSON backup
          </Button>
          <Button variant="outline" className="text-danger border-danger/30" onClick={() => void logout()}>
            <LogOut className="h-4 w-4" />
            Sign out
          </Button>
        </CardContent>
      </Card>
    </div>
  )
}

