/** Small shared pieces for job screens. */

export function dday(deadline) {
  if (!deadline) return { label: '상시·확인 필요', urgent: false }
  const today = new Date(new Date().toDateString())
  const days = Math.round((new Date(deadline + 'T00:00:00') - today) / 86400000)
  if (days < 0) return { label: '마감', urgent: false, closed: true }
  if (days === 0) return { label: '오늘 마감', urgent: true }
  return { label: `D-${days}`, urgent: days <= 3 }
}

export function Deadline({ date }) {
  const d = dday(date)
  return (
    <span className={`whitespace-nowrap text-sm font-semibold ${d.urgent ? 'text-[#b26b00] dark:text-[#fbb315]' : d.closed ? 'text-ink-muted' : ''}`}>
      {d.urgent && <span aria-hidden="true">⚠ </span>}{d.label}
    </span>
  )
}

const BADGE = {
  MOCK: { text: '테스트 데이터', cls: 'border-critical/50 text-critical' },
  LINK_ONLY: { text: '직접 저장', cls: 'border-line text-ink-muted' },
}

export function SourceBadge({ code, name }) {
  const b = BADGE[code] ?? { text: name, cls: 'border-signal/40 text-signal' }
  return <span className={`whitespace-nowrap rounded-control border px-2 py-0.5 text-xs ${b.cls}`}>{b.text}</span>
}

export function Chips({ items, max = 6 }) {
  if (!items?.length) return null
  return (
    <ul className="flex flex-wrap gap-1.5" aria-label="키워드">
      {items.slice(0, max).map((k) => <li key={k} className="rounded-control bg-canvas px-2 py-0.5 text-xs text-ink-muted">{k}</li>)}
      {items.length > max && <li className="px-1 text-xs text-ink-muted">+{items.length - max}</li>}
    </ul>
  )
}

export const fmtDateTime = (s) => (s ? s.slice(0, 16).replace('T', ' ') : '—')
