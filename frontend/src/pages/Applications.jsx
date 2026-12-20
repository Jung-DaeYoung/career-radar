import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api, errorOf } from '../api/client'
import { Deadline, SourceBadge, fmtDateTime } from '../components/jobs'
import { STATUSES, STATUS_LABEL, StatusSelect, patchApplication } from '../components/tracking'
import { Alert, Button } from '../components/ui'

export default function Applications() {
  const [apps, setApps] = useState(null)
  const [error, setError] = useState('')
  const [tab, setTab] = useState('INTERESTED') // mobile: one status at a time

  useEffect(() => {
    api.get('/applications').then(setApps).catch((err) => setError(errorOf(err).message))
  }, [])

  const replace = (a) => setApps((list) => list.map((x) => (x.id === a.id ? a : x)))
  const remove = (id) => setApps((list) => list.filter((x) => x.id !== id))

  return (
    <section className="flex flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold">지원 현황</h1>
        <p className="mt-1 text-ink-muted">관심 등록한 공고부터 최종 결과까지 단계별로 관리합니다.</p>
      </div>
      <Alert>{error}</Alert>

      {apps && apps.length === 0 && (
        <div className="rounded-panel border border-line bg-surface p-6">
          <p className="font-semibold">아직 관심 등록한 공고가 없어요</p>
          <p className="mt-1 text-ink-muted">
            <Link to="/matches" className="text-signal">추천 공고</Link>나 <Link to="/jobs" className="text-signal">공고 검색</Link>에서 공고를 열고 "관심 등록"을 누르세요.
          </p>
        </div>
      )}

      {apps && apps.length > 0 && (
        <>
          <div role="tablist" aria-label="지원 단계" className="flex gap-1 overflow-x-auto md:hidden">
            {STATUSES.map(([k, label]) => (
              <button key={k} role="tab" aria-selected={tab === k} onClick={() => setTab(k)}
                className={`whitespace-nowrap rounded-control px-3 py-1.5 text-sm ${tab === k ? 'bg-signal/10 font-semibold text-signal' : 'text-ink-muted'}`}>
                {label} {apps.filter((a) => a.status === k).length}
              </button>
            ))}
          </div>
          <div className="md:grid md:grid-cols-[repeat(7,minmax(200px,1fr))] md:gap-3 md:overflow-x-auto md:pb-2">
            {STATUSES.map(([k, label]) => {
              const items = apps.filter((a) => a.status === k)
              return (
                <section key={k} aria-label={label} className={`${tab === k ? 'flex' : 'hidden'} flex-col gap-2 md:flex`}>
                  <h2 className="hidden items-baseline justify-between px-1 text-sm font-semibold md:flex">
                    {label}<span className="tabular-nums text-ink-muted">{items.length}</span>
                  </h2>
                  {items.length === 0 && <p className="rounded-panel border border-dashed border-line px-3 py-4 text-center text-sm text-ink-muted">없음</p>}
                  {items.map((a) => <Card key={a.id} app={a} onChange={replace} onRemove={remove} />)}
                </section>
              )
            })}
          </div>
        </>
      )}
    </section>
  )
}

function Card({ app, onChange, onRemove }) {
  const [editing, setEditing] = useState(false)
  const [history, setHistory] = useState(null)
  const [confirmDelete, setConfirmDelete] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function run(fn) {
    setBusy(true)
    setError('')
    try { await fn() } catch (err) { setError(errorOf(err).message) } finally { setBusy(false) }
  }
  const save = (changes) => run(async () => { onChange(await patchApplication(app, changes)); setHistory(null); setEditing(false) })
  const toggleHistory = () => (history ? setHistory(null) : run(async () => setHistory(await api.get(`/applications/${app.id}/history`))))
  const del = () => run(async () => { await api.delete(`/applications/${app.id}`); onRemove(app.id) })

  return (
    <article className="flex flex-col gap-2 rounded-panel border border-line bg-surface p-3 text-sm">
      <div className="flex items-start justify-between gap-2">
        <Deadline date={app.deadlineAt} />
        <SourceBadge code={app.sourceCode} name={app.sourceName} />
      </div>
      <div className="min-w-0">
        <Link to={`/jobs/${app.jobPostId}`} className="font-semibold break-words hover:text-signal">{app.title}</Link>
        <p className="text-ink-muted">{app.companyName}</p>
      </div>
      <label className="sr-only" htmlFor={`status-${app.id}`}>단계</label>
      <StatusSelect id={`status-${app.id}`} value={app.status} disabled={busy} onChange={(status) => save({ status })} />

      {editing ? (
        <EditForm app={app} busy={busy} onSave={save} onCancel={() => setEditing(false)} />
      ) : (
        <dl className="grid grid-cols-[64px_1fr] gap-x-2 gap-y-1 text-[13px]">
          {app.appliedAt && <><dt className="text-ink-muted">지원일</dt><dd>{app.appliedAt}</dd></>}
          {app.interviewAt && <><dt className="text-ink-muted">면접</dt><dd>{fmtDateTime(app.interviewAt)}</dd></>}
          {app.nextAction && <><dt className="text-ink-muted">다음 할 일</dt><dd className="break-words">{app.nextAction}</dd></>}
          {app.memo && <><dt className="text-ink-muted">메모</dt><dd className="whitespace-pre-wrap break-words">{app.memo}</dd></>}
        </dl>
      )}

      {history && (
        <ol className="border-t border-line pt-2 text-[13px] text-ink-muted">
          {history.map((h, i) => (
            <li key={i}><span className="tabular-nums">{fmtDateTime(h.changedAt)}</span> {h.fromStatus ? `${STATUS_LABEL[h.fromStatus]} → ` : ''}{STATUS_LABEL[h.toStatus]}</li>
          ))}
        </ol>
      )}
      <Alert>{error}</Alert>
      {!editing && (
        <div className="flex flex-wrap gap-3 border-t border-line pt-2 text-[13px]">
          <button className="text-signal" onClick={() => setEditing(true)}>메모·일정</button>
          <button className="text-ink-muted hover:text-ink" onClick={toggleHistory} aria-expanded={Boolean(history)}>이력</button>
          {confirmDelete ? (
            <><button className="font-semibold text-critical" onClick={del} disabled={busy}>삭제 확인</button><button className="text-ink-muted" onClick={() => setConfirmDelete(false)}>취소</button></>
          ) : <button className="ml-auto text-ink-muted hover:text-critical" onClick={() => setConfirmDelete(true)}>삭제</button>}
        </div>
      )}
    </article>
  )
}

function EditForm({ app, busy, onSave, onCancel }) {
  const [v, setV] = useState({
    appliedAt: app.appliedAt ?? '', interviewAt: app.interviewAt?.slice(0, 16) ?? '', nextAction: app.nextAction ?? '', memo: app.memo ?? '',
  })
  const set = (k) => (e) => setV({ ...v, [k]: e.target.value })
  const id = (k) => `${k}-${app.id}`
  const input = 'h-9 rounded-control border border-line bg-surface px-2'
  return (
    <form className="flex flex-col gap-2" onSubmit={(e) => { e.preventDefault(); onSave(v) }}>
      <label htmlFor={id('appliedAt')} className="text-[13px] font-semibold">지원일</label>
      <input id={id('appliedAt')} type="date" value={v.appliedAt} onChange={set('appliedAt')} className={input} />
      <label htmlFor={id('interviewAt')} className="text-[13px] font-semibold">면접 일시</label>
      <input id={id('interviewAt')} type="datetime-local" value={v.interviewAt} onChange={set('interviewAt')} className={input} />
      <label htmlFor={id('nextAction')} className="text-[13px] font-semibold">다음 할 일</label>
      <input id={id('nextAction')} maxLength={500} value={v.nextAction} onChange={set('nextAction')} className={input} />
      <label htmlFor={id('memo')} className="text-[13px] font-semibold">메모</label>
      <textarea id={id('memo')} maxLength={2000} rows={4} value={v.memo} onChange={set('memo')} className="rounded-control border border-line bg-surface p-2" />
      <div className="flex gap-2">
        <Button type="submit" disabled={busy} className="h-9 flex-1 text-sm">저장</Button>
        <Button type="button" variant="ghost" onClick={onCancel} className="h-9 text-sm">취소</Button>
      </div>
    </form>
  )
}
