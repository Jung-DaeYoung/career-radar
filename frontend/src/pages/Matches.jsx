import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { api, errorOf } from '../api/client'
import { Chips, Deadline, SourceBadge } from '../components/jobs'
import { DISCLAIMER, RequiredCheck, Score } from '../components/match'
import { Alert } from '../components/ui'

export default function Matches() {
  const [params, setParams] = useSearchParams()
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const page = Number(params.get('page') ?? 0)
  const minScore = params.get('minScore') ?? ''

  useEffect(() => {
    const query = Object.fromEntries([...params.entries()].filter(([, v]) => v))
    api.get('/matches', { params: query }).then((d) => { setError(''); setData(d) }).catch((err) => setError(errorOf(err).message))
  }, [params])

  const set = (k, v) => { const n = new URLSearchParams(params); if (v === '' || v == null) n.delete(k); else n.set(k, v); if (k !== 'page') n.delete('page'); setParams(n) }
  const pages = data ? Math.ceil(data.total / data.size) : 0

  return (
    <section className="flex flex-col gap-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold">추천 공고</h1>
          <p className="mt-1 text-ink-muted">진행 중인 공고를 내 프로필과 비교한 점수 순서입니다.</p>
        </div>
        <label className="flex items-center gap-2 text-sm font-semibold">최소 점수
          <select value={minScore} onChange={(e) => set('minScore', e.target.value)} className="h-10 rounded-control border border-line bg-surface px-3 text-[15px] font-normal">
            <option value="">전체</option><option value="40">40점 이상</option><option value="60">60점 이상</option><option value="80">80점 이상</option>
          </select>
        </label>
      </div>

      <Alert>{error}</Alert>

      {data && (
        <div className="rounded-panel border border-line bg-surface">
          {data.items.length === 0 ? (
            <div className="p-6">
              <p className="font-semibold">추천할 공고가 없어요</p>
              <p className="mt-1 text-ink-muted">
                <Link to="/sources" className="text-signal">수집 상태</Link>에서 공고를 모으거나, <Link to="/profile" className="text-signal">취업 프로필</Link>에 기술과 희망 직무를 채우면 점수가 계산됩니다.
              </p>
            </div>
          ) : (
            <ol className="divide-y divide-line">
              {data.items.map((m) => (
                <li key={m.jobId} className="grid gap-3 px-4 py-4 sm:grid-cols-[72px_1fr_auto] sm:items-start">
                  <Score value={m.score} />
                  <div className="min-w-0">
                    <Link to={`/jobs/${m.jobId}`} className="font-semibold hover:text-signal">{m.title}</Link>
                    <p className="mt-0.5 text-sm text-ink-muted">{[m.companyName, m.region].filter(Boolean).join(' · ')}</p>
                    <div className="mt-1"><RequiredCheck value={m.requiredCheck} /></div>
                    {m.missingSkills.length > 0 && <div className="mt-2 flex items-center gap-2 text-sm"><span className="text-ink-muted">부족</span><Chips items={m.missingSkills} max={4} /></div>}
                  </div>
                  <div className="flex items-center gap-3 sm:flex-col sm:items-end">
                    <Deadline date={m.deadlineAt} />
                    <SourceBadge code={m.sourceCode} name={m.sourceName} />
                  </div>
                </li>
              ))}
            </ol>
          )}
          {pages > 1 && (
            <nav aria-label="페이지" className="flex items-center justify-between border-t border-line px-4 py-3 text-sm">
              <button disabled={page === 0} onClick={() => set('page', page - 1)} className="text-signal disabled:text-ink-muted">이전</button>
              <span className="text-ink-muted">{page + 1} / {pages}</span>
              <button disabled={page + 1 >= pages} onClick={() => set('page', page + 1)} className="text-signal disabled:text-ink-muted">다음</button>
            </nav>
          )}
        </div>
      )}
      <p className="text-sm text-ink-muted">{DISCLAIMER}</p>
    </section>
  )
}
