import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api, errorOf } from '../api/client'
import { Alert, Button } from './ui'

export const DISCLAIMER = '추천 결과는 참고 자료이며 합격 가능성을 보장하지 않습니다.'

const CHECK = {
  MET: { text: '필수 조건 충족', cls: 'text-[#0a7d1a] dark:text-[#0aac23]', icon: '●' },
  NOT_MET: { text: '필수 조건 미충족', cls: 'text-critical', icon: '▲' },
  UNKNOWN: { text: '필수 조건 확인 필요', cls: 'text-ink-muted', icon: '○' },
}

export function RequiredCheck({ value }) {
  const c = CHECK[value] ?? CHECK.UNKNOWN
  return <span className={`whitespace-nowrap text-sm ${c.cls}`}><span aria-hidden="true">{c.icon} </span>{c.text}</span>
}

/** Score as a number with a thin one-hue meter; the number carries the meaning, the bar is a glance aid. */
export function Score({ value, size = 'md' }) {
  return (
    <div className={size === 'lg' ? 'w-28' : 'w-16'}>
      <p className={`font-semibold tabular-nums ${size === 'lg' ? 'text-4xl' : 'text-xl'}`}>{value}<span className="text-sm font-normal text-ink-muted">점</span></p>
      <div className="mt-1 h-1.5 rounded-full bg-canvas" role="meter" aria-valuemin={0} aria-valuemax={100} aria-valuenow={value} aria-label="매칭 점수">
        <div className="h-full rounded-full bg-signal" style={{ width: `${value}%` }} />
      </div>
    </div>
  )
}

function Breakdown({ parts }) {
  return (
    <dl className="flex flex-col gap-3">
      {parts.map((p) => (
        <div key={p.key} className="grid grid-cols-[88px_1fr_64px] items-center gap-3 text-[15px]">
          <dt className="text-ink-muted">{p.label}</dt>
          <dd className="min-w-0">
            {p.points == null ? (
              <div className="h-1.5 rounded-full border border-dashed border-line" />
            ) : (
              <div className="h-1.5 rounded-full bg-canvas"><div className="h-full rounded-full bg-signal" style={{ width: `${(p.points / p.max) * 100}%` }} /></div>
            )}
            <p className="mt-1 truncate text-sm text-ink-muted" title={p.note}>{p.note}</p>
          </dd>
          <dd className="text-right text-sm tabular-nums">{p.points == null ? '확인 필요' : `${p.points}/${p.max}`}</dd>
        </div>
      ))}
    </dl>
  )
}

function Quoted({ title, items }) {
  if (!items?.length) return null
  return (
    <div>
      <h4 className="text-sm font-semibold">{title}</h4>
      <ul className="mt-1 flex flex-col gap-1 text-[15px]">
        {items.map((i) => <li key={i.text}>{i.text} <span className="text-sm text-ink-muted">— “{i.quote}”</span></li>)}
      </ul>
    </div>
  )
}

function List({ title, items }) {
  if (!items?.length) return null
  return (
    <div>
      <h4 className="text-sm font-semibold">{title}</h4>
      <ul className="mt-1 list-disc pl-5 text-[15px]">{items.map((x) => <li key={x}>{x}</li>)}</ul>
    </div>
  )
}

/** Score, breakdown and the on-demand AI explanation for one posting. */
export function MatchPanel({ jobId }) {
  const [m, setM] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api.get(`/matches/${jobId}`).then((d) => { setError(''); setM(d) }).catch((err) => setError(errorOf(err).message))
  }, [jobId])

  async function explain() {
    setBusy(true)
    setError('')
    try {
      setM(await api.post(`/matches/${jobId}/explain`))
    } catch (err) {
      setError(errorOf(err).message)
    } finally {
      setBusy(false)
    }
  }

  if (!m) return error ? <Alert>{error}</Alert> : null
  const e = m.explanation
  const r = m.requirements

  return (
    <section aria-labelledby="match-title" className="rounded-panel border border-line bg-surface p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h2 id="match-title" className="text-lg font-semibold">내 프로필과의 매칭</h2>
          <div className="mt-1"><RequiredCheck value={m.requiredCheck} /></div>
        </div>
        <Score value={m.score} size="lg" />
      </div>
      {m.requiredNotes.length > 0 && <ul className="mt-3 text-sm text-ink-muted">{m.requiredNotes.map((n) => <li key={n}>{n}</li>)}</ul>}

      <div className="mt-6"><Breakdown parts={m.breakdown} /></div>

      {(m.matchedSkills.length > 0 || m.missingSkills.length > 0) && (
        <div className="mt-6 grid gap-4 sm:grid-cols-2">
          <List title="보유한 공고 기술" items={m.matchedSkills} />
          <List title="부족한 공고 기술" items={m.missingSkills} />
        </div>
      )}

      <div className="mt-6 border-t border-line pt-6">
        <h3 className="font-semibold">AI 추천 근거</h3>
        {m.explanationStatus === 'CONSENT_REQUIRED' && (
          <p className="mt-1 text-ink-muted"><Link to="/settings" className="text-signal">설정</Link>에서 AI 분석에 동의하면 추천 이유와 보완할 점을 만들어 드려요.</p>
        )}
        {m.explanationStatus === 'NOT_CONFIGURED' && (
          <p className="mt-1 text-ink-muted">AI 기능이 꺼져 있습니다. 서버 <code>.env</code>에 <code>GEMINI_API_KEY</code>를 넣고 재시작하세요. 점수는 AI 없이 계산됩니다.</p>
        )}
        {m.explanationStatus === 'NONE' && (
          <div className="mt-2 flex flex-col gap-2">
            <p className="text-ink-muted">
              {m.hasBody ? '공고 본문에서 요구조건을 뽑고, 프로필과 비교한 이유를 만듭니다.' : '이 공고는 본문이 없어 제목·키워드·점수만으로 설명합니다.'}
            </p>
            <Button onClick={explain} disabled={busy} className="self-start">{busy ? '만드는 중…' : 'AI 추천 근거 만들기'}</Button>
          </div>
        )}
        <div className="mt-2"><Alert>{error}</Alert></div>
        {e && (
          <div className="mt-3 flex flex-col gap-4">
            <p className="max-w-prose leading-relaxed">{e.summary}</p>
            {e.matchedProjects.length > 0 && (
              <div>
                <h4 className="text-sm font-semibold">관련 프로젝트</h4>
                <ul className="mt-1 text-[15px]">{e.matchedProjects.map((p) => <li key={p.project}><b className="font-semibold">{p.project}</b> — {p.reason}</li>)}</ul>
              </div>
            )}
            <List title="부족한 역량" items={e.gaps} />
            <List title="지원 전 보완할 점" items={e.toImprove} />
            <List title="확인 필요" items={e.unknowns} />
          </div>
        )}
      </div>

      {r && (
        <details className="mt-6 border-t border-line pt-4">
          <summary className="cursor-pointer font-semibold">AI가 본문에서 찾은 요구조건 (원문 인용)</summary>
          <div className="mt-3 flex flex-col gap-4">
            <Quoted title="필수 기술" items={r.requiredSkills} />
            <Quoted title="우대 기술" items={r.preferredSkills} />
            <Quoted title="주요 업무" items={r.duties} />
            <Quoted title="자격 요건" items={r.qualifications} />
            <Quoted title="우대 사항" items={r.preferences} />
          </div>
        </details>
      )}

      <p className="mt-6 text-sm text-ink-muted">{DISCLAIMER}</p>
    </section>
  )
}
