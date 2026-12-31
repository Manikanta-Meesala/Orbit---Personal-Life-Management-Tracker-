import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { Toaster } from 'sonner'
import { AppShell } from '@/components/layout/AppShell'
import { LoadingSkeleton } from '@/components/shared/states'
import { AuthProvider, useAuth } from '@/contexts/AuthContext'
import { ThemeProvider } from '@/contexts/ThemeContext'
import { ActivitiesPage } from '@/features/activities/ActivitiesPage'
import { AnalyticsPage } from '@/features/analytics/AnalyticsPage'
import { LoginPage } from '@/features/auth/LoginPage'
import { RegisterPage } from '@/features/auth/RegisterPage'
import { CalendarPage } from '@/features/calendar/CalendarPage'
import { DashboardPage } from '@/features/dashboard/DashboardPage'
import { FitnessPage } from '@/features/fitness/FitnessPage'
import { GoalsPage } from '@/features/goals/GoalsPage'
import { HabitsPage } from '@/features/habits/HabitsPage'
import { LifeAreasPage } from '@/features/life-areas/LifeAreasPage'
import { RoadmapsPage } from '@/features/roadmaps/RoadmapsPage'
import { SettingsPage } from '@/features/settings/SettingsPage'
import { TimetablePage } from '@/features/timetable/TimetablePage'
import { TodayPage } from '@/features/today/TodayPage'
import { WellnessPage } from '@/features/wellness/WellnessPage'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
})

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, isLoading } = useAuth()
  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background p-6">
        <div className="w-full max-w-md">
          <LoadingSkeleton rows={3} />
        </div>
      </div>
    )
  }
  return isAuthenticated ? <>{children}</> : <Navigate to="/login" replace />
}

function PublicOnlyRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, isLoading } = useAuth()
  if (isLoading) return null
  return isAuthenticated ? <Navigate to="/" replace /> : <>{children}</>
}

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <ThemeProvider>
        <AuthProvider>
          <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
            <Routes>
              <Route
                path="/login"
                element={
                  <PublicOnlyRoute>
                    <LoginPage />
                  </PublicOnlyRoute>
                }
              />
              <Route
                path="/register"
                element={
                  <PublicOnlyRoute>
                    <RegisterPage />
                  </PublicOnlyRoute>
                }
              />
              <Route
                element={
                  <ProtectedRoute>
                    <AppShell />
                  </ProtectedRoute>
                }
              >
                <Route path="/" element={<DashboardPage />} />
                <Route path="/today" element={<TodayPage />} />
                <Route path="/life-areas" element={<LifeAreasPage />} />
                <Route path="/goals" element={<GoalsPage />} />
                <Route path="/roadmaps" element={<RoadmapsPage />} />
                <Route path="/activities" element={<ActivitiesPage />} />
                <Route path="/timetable" element={<TimetablePage />} />
                <Route path="/calendar" element={<CalendarPage />} />
                <Route path="/fitness" element={<FitnessPage />} />
                <Route path="/habits" element={<HabitsPage />} />
                <Route path="/wellness" element={<WellnessPage />} />
                <Route path="/analytics" element={<AnalyticsPage />} />
                <Route path="/settings" element={<SettingsPage />} />
              </Route>
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </BrowserRouter>
          <Toaster richColors position="top-right" />
        </AuthProvider>
      </ThemeProvider>
    </QueryClientProvider>
  )
}

export default App

