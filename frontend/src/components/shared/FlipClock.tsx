import { useEffect, useState } from 'react'

interface ClockParts {
  hour: string
  minute: string
  second: string
  period?: string
}

function getClockParts(timezone: string, clockFormat: '12H' | '24H'): ClockParts {
  const formatter = new Intl.DateTimeFormat('en-US', {
    timeZone: timezone,
    hour12: clockFormat === '12H',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  })
  const parts = formatter.formatToParts(new Date())
  const get = (type: string) => parts.find((p) => p.type === type)?.value ?? '00'
  let hour = get('hour')
  if (clockFormat === '24H' && hour === '24') hour = '00'
  return {
    hour: hour.padStart(2, '0'),
    minute: get('minute').padStart(2, '0'),
    second: get('second').padStart(2, '0'),
    period: clockFormat === '12H' ? get('dayPeriod').toUpperCase() : undefined,
  }
}

function FlipTile({ value, label }: { value: string; label: string }) {
  return (
    <div className="flex flex-col items-center gap-1">
      <div className="flip-tile flex h-[44px] w-[48px] items-center justify-center rounded-[11px] overflow-hidden select-none">
        <span
          key={value}
          className="flip-digit-tick text-[22px] font-bold tracking-tight text-slate-900 dark:text-slate-100 tabular-nums leading-none"
        >
          {value}
        </span>
      </div>
      <span className="text-[9px] font-semibold uppercase tracking-[0.12em] text-muted-foreground leading-none">
        {label}
      </span>
    </div>
  )
}

export function FlipClock({
  timezone,
  clockFormat = '12H',
}: {
  timezone: string
  clockFormat?: '12H' | '24H'
}) {
  const [parts, setParts] = useState<ClockParts>(() => getClockParts(timezone, clockFormat))

  useEffect(() => {
    setParts(getClockParts(timezone, clockFormat))
    const timer = window.setInterval(() => {
      setParts(getClockParts(timezone, clockFormat))
    }, 1000)
    return () => window.clearInterval(timer)
  }, [timezone, clockFormat])

  return (
    <div
      className="flex items-start gap-1.5"
      aria-label={`Current time in ${timezone}: ${parts.hour}:${parts.minute}:${parts.second}${parts.period ? ` ${parts.period}` : ''}`}
    >
      <FlipTile value={parts.hour} label="HRS" />
      <FlipTile value={parts.minute} label="MIN" />
      <FlipTile value={parts.second} label="SEC" />
      {parts.period && (
        <div className="flex flex-col items-center gap-1">
          <div className="flip-tile flex h-[44px] w-[36px] items-center justify-center rounded-[11px] overflow-hidden select-none">
            <span className="text-[11px] font-bold tracking-wider text-primary dark:text-sky-300 leading-none">
              {parts.period}
            </span>
          </div>
          <span className="text-[9px] font-semibold uppercase tracking-[0.12em] text-muted-foreground leading-none">
            {clockFormat}
          </span>
        </div>
      )}
    </div>
  )
}
