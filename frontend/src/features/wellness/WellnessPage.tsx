import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { BookOpen, Heart, Lock, Moon, Sparkles } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { useAuth } from '@/contexts/AuthContext'
import { apiRequest } from '@/lib/api-client'

interface SleepSummary { recordCount: number; averageHours7d: number | null; consistencyStatus: string; lastNightHours: number | null }
interface SleepRecord { id: string; sleepDate: string; durationMinutes: number; qualityRating: number | null }
interface TimedRecord { id: string; sessionDate: string; activityType: string; durationMinutes: number; notes: string | null }
interface JournalEntry { id: string; entryDate: string; title: string | null; content: string; mood: string | null }
interface Book { id: string; title: string; author: string | null; totalPages: number; pagesRead: number; status: string }

export function WellnessPage() {
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const spiritualEnabled = user?.modules.find((m) => m.moduleKey === 'spiritual')?.enabled !== false
  const today = new Date().toISOString().slice(0, 10)

  const [tab, setTab] = useState<'sleep' | 'meditation' | 'journal' | 'spiritual' | 'reading'>('sleep')
  const [bedtime, setBedtime] = useState(`${today}T23:00`)
  const [wakeTime, setWakeTime] = useState(`${today}T06:30`)
  const [medMins, setMedMins] = useState(15)
  const [medNotes, setMedNotes] = useState('')
  const [jTitle, setJTitle] = useState('')
  const [jContent, setJContent] = useState('')
  const [spType, setSpType] = useState('Reflection')
  const [spMins, setSpMins] = useState(15)
  const [bookTitle, setBookTitle] = useState('')
  const [bookAuthor, setBookAuthor] = useState('')
  const [bookPages, setBookPages] = useState(250)

  const { data: sleepSummary } = useQuery({ queryKey: ['sleep-summary'], queryFn: () => apiRequest<SleepSummary>('/sleep/summary') })
  const { data: sleepRecords = [] } = useQuery({ queryKey: ['sleep-records'], queryFn: () => apiRequest<SleepRecord[]>('/sleep') })
  const { data: meditations = [] } = useQuery({ queryKey: ['meditation'], queryFn: () => apiRequest<TimedRecord[]>('/wellness/meditation') })
  const { data: journals = [] } = useQuery({ queryKey: ['journal'], queryFn: () => apiRequest<JournalEntry[]>('/wellness/journal') })
  const { data: spirituals = [] } = useQuery({ queryKey: ['spiritual'], queryFn: () => apiRequest<TimedRecord[]>('/wellness/spiritual'), enabled: spiritualEnabled })
  const { data: books = [] } = useQuery({ queryKey: ['books'], queryFn: () => apiRequest<Book[]>('/wellness/books') })

  const addSleep = useMutation({
    mutationFn: () => apiRequest('/sleep', {
      method: 'POST',
      body: { sleepDate: today, bedtime: new Date(bedtime).toISOString(), wakeTime: new Date(wakeTime).toISOString() },
    }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['sleep-records'] })
      queryClient.invalidateQueries({ queryKey: ['sleep-summary'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] })
      toast.success('Sleep record saved')
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : 'Invalid sleep times'),
  })

  const addMeditation = useMutation({
    mutationFn: () => apiRequest('/wellness/meditation', {
      method: 'POST',
      body: { sessionDate: today, activityType: 'MEDITATION', durationMinutes: medMins, notes: medNotes || null },
    }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['meditation'] })
      setMedNotes('')
      toast.success('Meditation logged')
    },
  })

  const addJournal = useMutation({
    mutationFn: () => apiRequest('/wellness/journal', {
      method: 'POST',
      body: { entryDate: today, title: jTitle || null, content: jContent },
    }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['journal'] })
      setJTitle(''); setJContent('')
      toast.success('Private journal saved')
    },
  })

  const addSpiritual = useMutation({
    mutationFn: () => apiRequest('/wellness/spiritual', {
      method: 'POST',
      body: { sessionDate: today, activityType: spType, durationMinutes: spMins },
    }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['spiritual'] })
      toast.success('Routine logged')
    },
  })

  const addBook = useMutation({
    mutationFn: () => apiRequest('/wellness/books', {
      method: 'POST',
      body: { title: bookTitle.trim(), author: bookAuthor || null, totalPages: bookPages },
    }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['books'] })
      setBookTitle(''); setBookAuthor('')
      toast.success('Book added')
    },
  })

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Wellness &amp; Recovery</h2>
          <p className="mt-1 text-xs text-muted-foreground">Sleep, meditation, protected private journal, reading, and optional routines.</p>
        </div>
        <div className="neu-inset inline-flex flex-wrap rounded-full p-1 gap-1">
          <Button size="sm" variant={tab === 'sleep' ? 'default' : 'ghost'} onClick={() => setTab('sleep')}>Sleep</Button>
          <Button size="sm" variant={tab === 'meditation' ? 'default' : 'ghost'} onClick={() => setTab('meditation')}>Meditation</Button>
          <Button size="sm" variant={tab === 'journal' ? 'default' : 'ghost'} onClick={() => setTab('journal')}>Journal</Button>
          {spiritualEnabled && (
            <Button size="sm" variant={tab === 'spiritual' ? 'default' : 'ghost'} onClick={() => setTab('spiritual')}>Spiritual</Button>
          )}
          <Button size="sm" variant={tab === 'reading' ? 'default' : 'ghost'} onClick={() => setTab('reading')}>Reading</Button>
        </div>
      </div>

      {tab === 'sleep' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2"><Moon className="h-4 w-4 text-primary" />Sleep Summary</CardTitle>
              <CardDescription>Track your sleep schedule and rest quality over time.</CardDescription>
            </CardHeader>
            <CardContent className="space-y-3">
              <div className="grid grid-cols-3 gap-2 text-center">
                <div className="rounded-control bg-surface-muted p-3">
                  <p className="text-lg font-semibold tabular-nums">
                    {sleepSummary?.lastNightHours != null ? `${sleepSummary.lastNightHours}h` : '—'}
                  </p>
                  <p className="text-[11px] text-muted-foreground">Latest</p>
                </div>
                <div className="rounded-control bg-surface-muted p-3">
                  <p className="text-lg font-semibold tabular-nums">
                    {sleepSummary?.averageHours7d != null ? `${sleepSummary.averageHours7d}h` : '—'}
                  </p>
                  <p className="text-[11px] text-muted-foreground">7d avg</p>
                </div>
                <div className="rounded-control bg-surface-muted p-3">
                  <Badge variant="muted">{sleepSummary?.consistencyStatus ?? 'NO_DATA'}</Badge>
                  <p className="text-[11px] text-muted-foreground mt-1">Consistency</p>
                </div>
              </div>
              {sleepRecords.slice(0, 5).map((r) => (
                <div key={r.id} className="flex justify-between rounded border border-border px-3 py-2 text-xs tabular-nums">
                  <span>{r.sleepDate}</span>
                  <span className="font-medium">{(r.durationMinutes / 60).toFixed(1)}h</span>
                </div>
              ))}
            </CardContent>
          </Card>

          <Card className="h-fit">
            <CardHeader><CardTitle>Log Sleep</CardTitle></CardHeader>
            <CardContent>
              <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); addSleep.mutate() }}>
                <div className="space-y-1"><Label>Bedtime</Label><Input type="datetime-local" value={bedtime} onChange={(e) => setBedtime(e.target.value)} required /></div>
                <div className="space-y-1"><Label>Wake-up time</Label><Input type="datetime-local" value={wakeTime} onChange={(e) => setWakeTime(e.target.value)} required /></div>
                <Button type="submit" size="sm" className="w-full">Save sleep record</Button>
              </form>
            </CardContent>
          </Card>
        </div>
      )}

      {tab === 'meditation' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <Card>
            <CardHeader><CardTitle className="flex items-center gap-2"><Heart className="h-4 w-4 text-primary" />Recent Sessions</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {meditations.map((m) => (
                <div key={m.id} className="flex justify-between rounded border border-border px-3 py-2 text-xs">
                  <span>{m.sessionDate} · {m.activityType}</span>
                  <span className="font-semibold tabular-nums">{m.durationMinutes} min</span>
                </div>
              ))}
            </CardContent>
          </Card>
          <Card className="h-fit">
            <CardHeader><CardTitle>Log Meditation</CardTitle></CardHeader>
            <CardContent>
              <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); addMeditation.mutate() }}>
                <Input type="number" min={1} value={medMins} onChange={(e) => setMedMins(Number(e.target.value))} placeholder="Minutes" />
                <Input placeholder="Notes (optional)" value={medNotes} onChange={(e) => setMedNotes(e.target.value)} />
                <Button type="submit" size="sm" className="w-full">Log session</Button>
              </form>
            </CardContent>
          </Card>
        </div>
      )}

      {tab === 'journal' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <Card>
            <CardHeader><CardTitle className="flex items-center gap-2"><Lock className="h-4 w-4 text-primary" />Private Entries</CardTitle></CardHeader>
            <CardContent className="space-y-2.5">
              {journals.map((j) => (
                <div key={j.id} className="rounded border border-border p-3 space-y-1">
                  <p className="text-xs font-semibold">{j.title || j.entryDate}</p>
                  <p className="text-xs text-muted-foreground whitespace-pre-wrap">{j.content}</p>
                </div>
              ))}
            </CardContent>
          </Card>
          <Card className="h-fit">
            <CardHeader><CardTitle>New Private Entry</CardTitle></CardHeader>
            <CardContent>
              <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); if (jContent.trim()) addJournal.mutate() }}>
                <Input placeholder="Title (optional)" value={jTitle} onChange={(e) => setJTitle(e.target.value)} />
                <textarea rows={5} className="w-full rounded-control border border-border bg-surface p-3 text-sm" placeholder="Your private reflection..." value={jContent} onChange={(e) => setJContent(e.target.value)} required />
                <Button type="submit" size="sm" className="w-full">Save entry</Button>
              </form>
            </CardContent>
          </Card>
        </div>
      )}

      {tab === 'spiritual' && spiritualEnabled && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <Card>
            <CardHeader><CardTitle className="flex items-center gap-2"><Sparkles className="h-4 w-4 text-primary" />Routine History</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {spirituals.map((s) => (
                <div key={s.id} className="flex justify-between rounded border border-border px-3 py-2 text-xs">
                  <span>{s.sessionDate} · {s.activityType}</span>
                  <span className="font-semibold tabular-nums">{s.durationMinutes} min</span>
                </div>
              ))}
            </CardContent>
          </Card>
          <Card className="h-fit">
            <CardHeader>
              <CardTitle>Log Personal Routine</CardTitle>
              <CardDescription>Fully optional — can be disabled anytime in Settings.</CardDescription>
            </CardHeader>
            <CardContent>
              <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); addSpiritual.mutate() }}>
                <Input placeholder="Activity type (e.g., Prayer, Reading, Reflection)" value={spType} onChange={(e) => setSpType(e.target.value)} />
                <Input type="number" min={1} value={spMins} onChange={(e) => setSpMins(Number(e.target.value))} />
                <Button type="submit" size="sm" className="w-full">Log routine</Button>
              </form>
            </CardContent>
          </Card>
        </div>
      )}

      {tab === 'reading' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <Card>
            <CardHeader><CardTitle className="flex items-center gap-2"><BookOpen className="h-4 w-4 text-primary" />Book Library</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {books.map((b) => (
                <div key={b.id} className="rounded border border-border px-3 py-2.5 text-xs flex justify-between items-center">
                  <div>
                    <p className="font-medium text-sm">{b.title}</p>
                    <p className="text-muted-foreground">{b.author ?? 'Unknown author'}</p>
                  </div>
                  <Badge variant="muted" className="tabular-nums">{b.pagesRead}/{b.totalPages}p</Badge>
                </div>
              ))}
            </CardContent>
          </Card>
          <Card className="h-fit">
            <CardHeader><CardTitle>Add Book</CardTitle></CardHeader>
            <CardContent>
              <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); if (bookTitle.trim()) addBook.mutate() }}>
                <Input placeholder="Book title" value={bookTitle} onChange={(e) => setBookTitle(e.target.value)} required />
                <Input placeholder="Author" value={bookAuthor} onChange={(e) => setBookAuthor(e.target.value)} />
                <Input type="number" min={1} value={bookPages} onChange={(e) => setBookPages(Number(e.target.value))} />
                <Button type="submit" size="sm" className="w-full">Add book</Button>
              </form>
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  )
}

