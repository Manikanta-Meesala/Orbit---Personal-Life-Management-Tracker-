import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { Dumbbell, Plus, Trophy } from 'lucide-react'
import { EmptyState } from '@/components/shared/states'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { apiRequest } from '@/lib/api-client'

interface Exercise { id: string; name: string; muscleGroup: string }
interface WorkoutSet { id: string; exerciseId: string; setNumber: number; reps: number; weightKg: number; pr: boolean }
interface SessionWithSets {
  session: { id: string; title: string; workoutDate: string; muscleGroup: string | null; durationMinutes: number }
  sets: WorkoutSet[]
}
interface BodyMeasurement { id: string; measuredDate: string; weightKg: number | null; chestCm: number | null; waistCm: number | null; armsCm: number | null }

export function FitnessPage() {
  const queryClient = useQueryClient()
  const [tab, setTab] = useState<'workouts' | 'exercises' | 'measurements'>('workouts')
  const today = new Date().toISOString().slice(0, 10)

  const [exName, setExName] = useState('')
  const [exGroup, setExGroup] = useState('Chest')
  const [wsTitle, setWsTitle] = useState('')
  const [wsDuration, setWsDuration] = useState(60)
  const [selectedSessionId, setSelectedSessionId] = useState('')
  const [setExId, setSetExId] = useState('')
  const [setReps, setSetReps] = useState(10)
  const [setWeight, setSetWeight] = useState(40)
  const [mWeight, setMWeight] = useState('')
  const [mChest, setMChest] = useState('')
  const [mWaist, setMWaist] = useState('')
  const [mArms, setMArms] = useState('')

  const { data: exercises = [] } = useQuery({ queryKey: ['fitness-exercises'], queryFn: () => apiRequest<Exercise[]>('/fitness/exercises') })
  const { data: sessions = [] } = useQuery({ queryKey: ['fitness-sessions'], queryFn: () => apiRequest<SessionWithSets[]>('/fitness/sessions') })
  const { data: measurements = [] } = useQuery({ queryKey: ['fitness-measurements'], queryFn: () => apiRequest<BodyMeasurement[]>('/fitness/body-measurements') })

  const addExercise = useMutation({
    mutationFn: () => apiRequest('/fitness/exercises', { method: 'POST', body: { name: exName.trim(), muscleGroup: exGroup } }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['fitness-exercises'] })
      setExName('')
      toast.success('Exercise added')
    },
  })

  const addSession = useMutation({
    mutationFn: () => apiRequest<{ id: string }>('/fitness/sessions', {
      method: 'POST',
      body: { workoutDate: today, title: wsTitle.trim(), durationMinutes: wsDuration },
    }),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['fitness-sessions'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      setSelectedSessionId(created.id)
      setWsTitle('')
      toast.success('Workout logged')
    },
  })

  const addSet = useMutation({
    mutationFn: () => apiRequest<WorkoutSet>(`/fitness/sessions/${selectedSessionId}/sets`, {
      method: 'POST',
      body: { exerciseId: setExId, reps: setReps, weightKg: setWeight },
    }),
    onSuccess: (res) => {
      queryClient.invalidateQueries({ queryKey: ['fitness-sessions'] })
      toast.success(res.pr ? 'Set logged — NEW PERSONAL RECORD!' : 'Set logged')
    },
  })

  const addMeasurement = useMutation({
    mutationFn: () => apiRequest('/fitness/body-measurements', {
      method: 'POST',
      body: {
        measuredDate: today,
        weightKg: mWeight ? Number(mWeight) : null,
        chestCm: mChest ? Number(mChest) : null,
        waistCm: mWaist ? Number(mWaist) : null,
        armsCm: mArms ? Number(mArms) : null,
      },
    }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['fitness-measurements'] })
      setMWeight(''); setMChest(''); setMWaist(''); setMArms('')
      toast.success('Measurement saved')
    },
  })

  const exMap = new Map(exercises.map((e) => [e.id, e.name]))

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Fitness &amp; Bodybuilding</h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Track workouts, sets, reps, weight, automatic PRs, and body measurements.
          </p>
        </div>
        <div className="neu-inset inline-flex rounded-full p-1 gap-1">
          <Button size="sm" variant={tab === 'workouts' ? 'default' : 'ghost'} onClick={() => setTab('workouts')}>Workouts</Button>
          <Button size="sm" variant={tab === 'exercises' ? 'default' : 'ghost'} onClick={() => setTab('exercises')}>Exercises</Button>
          <Button size="sm" variant={tab === 'measurements' ? 'default' : 'ghost'} onClick={() => setTab('measurements')}>Measurements</Button>
        </div>
      </div>

      {tab === 'workouts' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
          <div className="lg:col-span-2 space-y-3">
            {sessions.length === 0 ? (
              <EmptyState icon={Dumbbell} title="No workouts logged yet" description="Create your first workout session to start tracking sets and personal records." />
            ) : (
              sessions.map(({ session, sets }) => (
                <Card key={session.id}>
                  <CardHeader className="pb-2">
                    <div className="flex items-center justify-between">
                      <div>
                        <CardTitle className="text-base">{session.title}</CardTitle>
                        <CardDescription className="tabular-nums">{session.workoutDate} · {session.durationMinutes} min</CardDescription>
                      </div>
                      <Button size="sm" variant={selectedSessionId === session.id ? 'default' : 'outline'} onClick={() => setSelectedSessionId(session.id)}>
                        Log set
                      </Button>
                    </div>
                  </CardHeader>
                  <CardContent className="space-y-1.5">
                    {sets.map((s) => (
                      <div key={s.id} className="flex items-center justify-between text-xs rounded border border-border px-3 py-1.5 tabular-nums">
                        <span className="font-medium">{exMap.get(s.exerciseId) ?? 'Exercise'} · Set {s.setNumber}</span>
                        <div className="flex items-center gap-2">
                          <span>{s.weightKg} kg × {s.reps}</span>
                          {s.pr && <Badge variant="success"><Trophy className="h-3 w-3" />PR</Badge>}
                        </div>
                      </div>
                    ))}
                  </CardContent>
                </Card>
              ))
            )}
          </div>

          <div className="space-y-4">
            <Card>
              <CardHeader><CardTitle>New Workout</CardTitle></CardHeader>
              <CardContent>
                <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); if (wsTitle.trim()) addSession.mutate() }}>
                  <Input placeholder="e.g., Push Day (Chest/Shoulders)" value={wsTitle} onChange={(e) => setWsTitle(e.target.value)} required />
                  <Input type="number" min={1} value={wsDuration} onChange={(e) => setWsDuration(Number(e.target.value))} placeholder="Duration (min)" />
                  <Button type="submit" size="sm" className="w-full"><Plus className="h-3.5 w-3.5" />Create session</Button>
                </form>
              </CardContent>
            </Card>

            {selectedSessionId && (
              <Card>
                <CardHeader><CardTitle>Add Set (auto PR check)</CardTitle></CardHeader>
                <CardContent>
                  <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); if (setExId) addSet.mutate() }}>
                    <select className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm" value={setExId} onChange={(e) => setSetExId(e.target.value)} required>
                      <option value="">Select exercise...</option>
                      {exercises.map((ex) => <option key={ex.id} value={ex.id}>{ex.name} ({ex.muscleGroup})</option>)}
                    </select>
                    <div className="grid grid-cols-2 gap-2">
                      <div><Label className="text-[11px]">Weight (kg)</Label><Input type="number" step="0.5" value={setWeight} onChange={(e) => setSetWeight(Number(e.target.value))} /></div>
                      <div><Label className="text-[11px]">Reps</Label><Input type="number" min={0} value={setReps} onChange={(e) => setSetReps(Number(e.target.value))} /></div>
                    </div>
                    <Button type="submit" size="sm" className="w-full">Save set</Button>
                  </form>
                </CardContent>
              </Card>
            )}
          </div>
        </div>
      )}

      {tab === 'exercises' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <Card>
            <CardHeader><CardTitle>Exercise Library ({exercises.length})</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {exercises.map((ex) => (
                <div key={ex.id} className="flex items-center justify-between rounded-control border border-border px-3 py-2 text-sm">
                  <span className="font-medium">{ex.name}</span>
                  <Badge variant="muted">{ex.muscleGroup}</Badge>
                </div>
              ))}
            </CardContent>
          </Card>
          <Card className="h-fit">
            <CardHeader><CardTitle>Add Custom Exercise</CardTitle></CardHeader>
            <CardContent>
              <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); if (exName.trim()) addExercise.mutate() }}>
                <Input placeholder="e.g., Incline Dumbbell Press" value={exName} onChange={(e) => setExName(e.target.value)} required />
                <select className="flex h-9 w-full rounded-control border border-border bg-surface px-3 text-sm" value={exGroup} onChange={(e) => setExGroup(e.target.value)}>
                  {['Chest', 'Back', 'Shoulders', 'Arms', 'Legs', 'Core', 'Cardio'].map((g) => <option key={g} value={g}>{g}</option>)}
                </select>
                <Button type="submit" size="sm" className="w-full">Add exercise</Button>
              </form>
            </CardContent>
          </Card>
        </div>
      )}

      {tab === 'measurements' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <Card>
            <CardHeader><CardTitle>Body Measurements History</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {measurements.length === 0 ? (
                <p className="text-xs text-muted-foreground">No body measurements logged yet.</p>
              ) : (
                measurements.map((m) => (
                  <div key={m.id} className="rounded-control border border-border px-3 py-2 text-xs tabular-nums flex flex-wrap gap-3 justify-between">
                    <span className="font-medium">{m.measuredDate}</span>
                    <span className="text-muted-foreground">
                      {m.weightKg != null && `${m.weightKg}kg `}
                      {m.chestCm != null && `Chest:${m.chestCm}cm `}
                      {m.waistCm != null && `Waist:${m.waistCm}cm `}
                      {m.armsCm != null && `Arms:${m.armsCm}cm`}
                    </span>
                  </div>
                ))
              )}
            </CardContent>
          </Card>
          <Card className="h-fit">
            <CardHeader><CardTitle>Log Today ({today})</CardTitle></CardHeader>
            <CardContent>
              <form className="grid grid-cols-2 gap-3" onSubmit={(e) => { e.preventDefault(); addMeasurement.mutate() }}>
                <Input type="number" step="0.1" placeholder="Weight (kg)" value={mWeight} onChange={(e) => setMWeight(e.target.value)} />
                <Input type="number" step="0.1" placeholder="Chest (cm)" value={mChest} onChange={(e) => setMChest(e.target.value)} />
                <Input type="number" step="0.1" placeholder="Waist (cm)" value={mWaist} onChange={(e) => setMWaist(e.target.value)} />
                <Input type="number" step="0.1" placeholder="Arms (cm)" value={mArms} onChange={(e) => setMArms(e.target.value)} />
                <Button type="submit" size="sm" className="col-span-2">Save measurement</Button>
              </form>
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  )
}

