import { Link } from 'react-router'

export default function CompletenessMeter({ data }) {
  if (!data) return null
  return (
    <div>
      <div className="flex items-baseline justify-between">
        <span className="font-semibold">프로필 완성도</span>
        <span className="text-2xl font-semibold">{data.percent}%</span>
      </div>
      <div className="mt-2 h-2 rounded-full bg-line" role="progressbar" aria-valuenow={data.percent} aria-valuemin={0} aria-valuemax={100} aria-label="프로필 완성도">
        <div className="h-2 rounded-full bg-signal" style={{ width: `${data.percent}%` }} />
      </div>
      {data.missing.length > 0 && (
        <p className="mt-2 text-sm text-ink-muted">
          채울 항목:{' '}
          {data.missing.map((m, i) => (
            <span key={m.key}>{i > 0 && ', '}<Link to={`/profile#${m.key}`} className="text-signal">{m.label}</Link></span>
          ))}
        </p>
      )}
    </div>
  )
}
