import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api, errorOf } from '../api/client'
import { Alert } from './ui'

/** Application statuses in pipeline order (REJECTED last, shown apart). */
export const STATUSES = [
  ['INTERESTED', '관심'], ['PREPARING', '지원 예정'], ['APPLIED', '지원 완료'], ['DOCUMENT_PASSED', '서류 합격'],
  ['INTERVIEWING', '면접'], ['ACCEPTED', '최종 합격'], ['REJECTED', '불합격'],
]
export const STATUS_LABEL = Object.fromEntries(STATUSES)

/** PATCH replaces every field, so always send the whole record with the change applied. */
export function patchApplication(app, changes) {
  const { status, appliedAt, interviewAt, memo, nextAction } = { ...app, ...changes }
  return api.patch(`/applications/${app.id}`, { status, appliedAt: appliedAt || null, interviewAt: interviewAt || null, memo, nextAction })
}

export function StatusSelect({ value, onChange, id, disabled }) {
  return (
    <select id={id} value={value} disabled={disabled} onChange={(e) => onChange(e.target.value)}
      className="h-9 w-full rounded-control border border-line bg-surface px-2 text-sm disabled:opacity-50">
      {STATUSES.map(([k, label]) => <option key={k} value={k}>{label}</option>)}
    </select>
  )
}

/** Job detail side panel: bookmark (= INTERESTED) or move the existing record along. */
export function TrackPanel({ jobId }) {
  const [app, setApp] = useState(undefined) // undefined = loading, null = not tracked
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get(`/applications/by-job/${jobId}`).then(setApp).catch((err) => { setApp(null); setError(errorOf(err).message) })
  }, [jobId])

  async function run(fn) {
    setBusy(true)
    setError('')
    try { await fn() } catch (err) { setError(errorOf(err).message) } finally { setBusy(false) }
  }

  if (app === undefined) return null
  if (!app) {
    return (
      <div className="flex flex-col gap-2">
        <button disabled={busy} onClick={() => run(async () => setApp(await api.post('/applications', { jobPostId: jobId })))}
          className="h-10 rounded-control border border-signal font-semibold text-signal hover:bg-signal/10 disabled:opacity-50">
          관심 등록
        </button>
        <Alert>{error}</Alert>
      </div>
    )
  }
  return (
    <div className="flex flex-col gap-2">
      <label htmlFor="track-status" className="text-sm font-semibold">지원 단계</label>
      <StatusSelect id="track-status" value={app.status} disabled={busy}
        onChange={(status) => run(async () => setApp(await patchApplication(app, { status })))} />
      <div className="flex justify-between text-sm">
        <Link to="/applications" className="text-signal">지원 현황에서 보기</Link>
        {/* only a bare bookmark is removed here; a record with progress is deleted on the board, with confirmation */}
        {app.status === 'INTERESTED' && (
          <button disabled={busy} className="text-ink-muted hover:text-critical"
            onClick={() => run(async () => { await api.delete(`/applications/${app.id}`); setApp(null) })}>
            관심 해제
          </button>
        )}
      </div>
      <Alert>{error}</Alert>
    </div>
  )
}
