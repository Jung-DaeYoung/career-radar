import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { api, errorOf } from '../../api/client'
import { Chips, Deadline, SourceBadge, fmtDateTime } from '../../components/jobs'
import { MatchPanel } from '../../components/match'
import { TrackPanel } from '../../components/tracking'
import { Alert, Button } from '../../components/ui'
import ManualJobForm from './ManualJobForm'

export default function JobDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [job, setJob] = useState(null)
  const [error, setError] = useState('')
  const [editing, setEditing] = useState(false)
  const [confirmDelete, setConfirmDelete] = useState(false)

  useEffect(() => {
    api.get(`/jobs/${id}`)
      .then((j) => { setError(''); setJob(j) })
      .catch((err) => { setJob(null); setError(errorOf(err).message) })
  }, [id])

  async function remove() {
    try {
      await api.delete(`/jobs/manual/${id}`)
      navigate('/jobs')
    } catch (err) {
      setError(errorOf(err).message)
    }
  }

  if (error && !job) return <div className="flex flex-col gap-4"><Alert>{error}</Alert><Link to="/jobs" className="text-signal">공고 검색으로</Link></div>
  if (!job) return null
  if (editing) return <ManualJobForm job={job} onSaved={(j) => { setJob(j); setEditing(false) }} onCancel={() => setEditing(false)} />

  const rows = [
    ['직무', job.jobCategory], ['고용 형태', job.employmentType], ['경력', job.careerRequirement],
    ['학력', job.educationRequirement], ['근무 지역', job.region], ['연봉', job.salaryText],
    ['게시일', job.postedAt], ['마감일', job.deadlineAt ?? '상시·확인 필요'],
    ['수집일', fmtDateTime(job.collectedAt)], ['최종 확인', fmtDateTime(job.lastCheckedAt)],
  ]

  return (
    <div className="flex flex-col gap-6 lg:grid lg:grid-cols-[1fr_300px] lg:items-start">
      <div className="flex min-w-0 flex-col gap-6">
      <MatchPanel jobId={job.id} />
      <article className="min-w-0 rounded-panel border border-line bg-surface p-6">
        <p className="text-ink-muted">{job.companyName}</p>
        <h1 className="mt-1 text-2xl font-semibold">{job.title}</h1>
        {job.sourceCode === 'MOCK' && <p className="mt-2 text-sm text-critical">테스트 데이터입니다. 실제 공고가 아닙니다.</p>}
        <dl className="mt-6 grid grid-cols-[88px_1fr] gap-y-2 text-[15px]">
          {rows.filter(([, v]) => v).map(([k, v]) => [
            <dt key={`${k}-t`} className="text-ink-muted">{k}</dt>, <dd key={`${k}-d`} className="break-words">{v}</dd>,
          ])}
        </dl>
        {job.keywords.length > 0 && <div className="mt-6"><h2 className="mb-2 text-sm font-semibold">키워드</h2><Chips items={job.keywords} max={30} /></div>}
        <div className="mt-6 border-t border-line pt-6">
          {job.body ? (
            <div className="max-w-prose whitespace-pre-wrap leading-relaxed">{job.body}</div>
          ) : (
            <p className="text-ink-muted">이 출처는 공고 본문을 제공하지 않습니다. 자격 요건과 상세 내용은 원문에서 확인하세요.</p>
          )}
        </div>
      </article>
      </div>

      <aside className="flex flex-col gap-4 rounded-panel border border-line bg-surface p-6 lg:sticky lg:top-6">
        <div className="flex items-center justify-between"><Deadline date={job.deadlineAt} /><SourceBadge code={job.sourceCode} name={job.sourceName} /></div>
        {job.status === 'CLOSED' && <p className="text-sm text-ink-muted">마감된 공고입니다.</p>}
        <a href={job.url} target="_blank" rel="noopener noreferrer"
          className="flex h-10 items-center justify-center rounded-control bg-signal font-semibold text-white hover:bg-signal-strong">
          원문 보기<span className="sr-only"> (새 창)</span>
        </a>
        <TrackPanel key={job.id} jobId={job.id} />
        <p className="text-sm text-ink-muted">출처: {job.sourceName}</p>
        {job.otherSources.length > 0 && (
          <div>
            <h2 className="text-sm font-semibold">같은 공고의 다른 출처</h2>
            <ul className="mt-1 text-sm">
              {job.otherSources.map((o) => <li key={o.id}><a href={o.url} target="_blank" rel="noopener noreferrer" className="text-signal">{o.sourceName}</a></li>)}
            </ul>
          </div>
        )}
        {job.owned && (
          <div className="flex gap-3 border-t border-line pt-4 text-sm">
            <button className="text-signal" onClick={() => setEditing(true)}>수정</button>
            {confirmDelete ? (
              <div className="flex flex-col gap-2">
                <p className="text-ink-muted">이 공고의 지원 기록(메모·이력)도 함께 삭제됩니다.</p>
                <div className="flex gap-3"><button className="font-semibold text-critical" onClick={remove}>삭제 확인</button><button className="text-ink-muted" onClick={() => setConfirmDelete(false)}>취소</button></div>
              </div>
            ) : <button className="text-ink-muted hover:text-critical" onClick={() => setConfirmDelete(true)}>삭제</button>}
          </div>
        )}
        <Alert>{error}</Alert>
        <Button variant="ghost" onClick={() => navigate(-1)}>목록으로</Button>
      </aside>
    </div>
  )
}
