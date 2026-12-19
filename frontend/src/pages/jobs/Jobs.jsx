import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { api, errorOf } from '../../api/client'
import { Chips, Deadline, SourceBadge } from '../../components/jobs'
import { Alert, Button } from '../../components/ui'
import ManualJobForm from './ManualJobForm'

const input = 'h-10 rounded-control border border-line bg-surface px-3 text-[15px]'
const FILTERS = ['q', 'skills', 'region', 'career', 'deadlineBefore', 'source', 'sort', 'status']

export default function Jobs() {
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [sources, setSources] = useState([])
  const [adding, setAdding] = useState(false)
  const page = Number(params.get('page') ?? 0)

  useEffect(() => { api.get('/sources').then(setSources).catch(() => {}) }, [])

  useEffect(() => {
    const query = Object.fromEntries([...params.entries()].filter(([, v]) => v))
    api.get('/jobs', { params: query })
      .then((d) => { setError(''); setData(d) })
      .catch((err) => setError(errorOf(err).message))
  }, [params])

  function onSearch(e) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    const next = new URLSearchParams()
    for (const k of FILTERS) {
      const v = k === 'status' ? (form.get(k) ? 'ALL' : '') : String(form.get(k) ?? '').trim()
      if (v) next.set(k, v)
    }
    setParams(next)
  }

  const go = (p) => { const n = new URLSearchParams(params); n.set('page', p); setParams(n) }
  const pages = data ? Math.ceil(data.total / data.size) : 0

  return (
    <section className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">공고 검색</h1>
        {!adding && <Button variant="ghost" onClick={() => setAdding(true)}>공고 링크 저장</Button>}
      </div>

      {adding && <ManualJobForm onSaved={(job) => navigate(`/jobs/${job.id}`)} onCancel={() => setAdding(false)} />}

      <form onSubmit={onSearch} className="flex flex-wrap items-end gap-3 rounded-panel border border-line bg-surface p-4" key={params.toString()}>
        <label className="flex flex-col gap-1 text-sm font-semibold">회사·제목
          <input name="q" defaultValue={params.get('q') ?? ''} className={`${input} w-48 font-normal`} />
        </label>
        <label className="flex flex-col gap-1 text-sm font-semibold">기술
          <input name="skills" defaultValue={params.get('skills') ?? ''} placeholder="java, react" className={`${input} w-40 font-normal`} />
        </label>
        <label className="flex flex-col gap-1 text-sm font-semibold">지역
          <input name="region" defaultValue={params.get('region') ?? ''} className={`${input} w-28 font-normal`} />
        </label>
        <label className="flex flex-col gap-1 text-sm font-semibold">신입/경력
          <select name="career" defaultValue={params.get('career') ?? ''} className={`${input} font-normal`}>
            <option value="">전체</option><option value="NEW">신입</option><option value="EXPERIENCED">경력</option>
          </select>
        </label>
        <label className="flex flex-col gap-1 text-sm font-semibold">마감일 이전
          <input type="date" name="deadlineBefore" defaultValue={params.get('deadlineBefore') ?? ''} className={`${input} font-normal`} />
        </label>
        <label className="flex flex-col gap-1 text-sm font-semibold">출처
          <select name="source" defaultValue={params.get('source') ?? ''} className={`${input} font-normal`}>
            <option value="">전체</option>
            {sources.map((s) => <option key={s.code} value={s.code}>{s.name}</option>)}
          </select>
        </label>
        <label className="flex flex-col gap-1 text-sm font-semibold">정렬
          <select name="sort" defaultValue={params.get('sort') ?? ''} className={`${input} font-normal`}>
            <option value="">최근 수집순</option><option value="deadline">마감 임박순</option>
          </select>
        </label>
        <label className="flex h-10 items-center gap-1.5 text-sm">
          <input type="checkbox" name="status" defaultChecked={params.get('status') === 'ALL'} /> 마감 포함
        </label>
        <Button type="submit">검색</Button>
      </form>

      <Alert>{error}</Alert>

      {data && (
        <div className="rounded-panel border border-line bg-surface">
          <p className="border-b border-line px-4 py-3 text-sm text-ink-muted">{data.total.toLocaleString()}건</p>
          {data.items.length === 0 ? (
            <div className="p-6">
              <p className="font-semibold">조건에 맞는 공고가 없어요</p>
              <p className="mt-1 text-ink-muted">
                필터를 줄여 보거나, <Link to="/sources" className="text-signal">수집 상태</Link>에서 수집을 실행하세요. API가 없는 사이트의 공고는 위의 '공고 링크 저장'으로 추가할 수 있습니다.
              </p>
            </div>
          ) : (
            <ul className="divide-y divide-line">
              {data.items.map((j) => (
                <li key={j.id} className="grid gap-2 px-4 py-4 sm:grid-cols-[72px_1fr_auto] sm:items-start">
                  <Deadline date={j.deadlineAt} />
                  <div className="min-w-0">
                    <Link to={`/jobs/${j.id}`} className="font-semibold hover:text-signal">{j.title}</Link>
                    <p className="mt-0.5 text-sm text-ink-muted">{[j.companyName, j.region, j.careerRequirement, j.employmentType].filter(Boolean).join(' · ')}</p>
                    <div className="mt-2"><Chips items={j.keywords} /></div>
                  </div>
                  <SourceBadge code={j.sourceCode} name={j.sourceName} />
                </li>
              ))}
            </ul>
          )}
          {pages > 1 && (
            <nav aria-label="페이지" className="flex items-center justify-between border-t border-line px-4 py-3 text-sm">
              <button disabled={page === 0} onClick={() => go(page - 1)} className="text-signal disabled:text-ink-muted">이전</button>
              <span className="text-ink-muted">{page + 1} / {pages}</span>
              <button disabled={page + 1 >= pages} onClick={() => go(page + 1)} className="text-signal disabled:text-ink-muted">다음</button>
            </nav>
          )}
        </div>
      )}
    </section>
  )
}
