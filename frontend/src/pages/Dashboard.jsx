import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api, errorOf } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import CompletenessMeter from '../components/CompletenessMeter'
import { Deadline } from '../components/jobs'
import { Score } from '../components/match'
import { STATUSES } from '../components/tracking'
import { Alert } from '../components/ui'

const panel = 'rounded-panel border border-line bg-surface p-6'

export default function Dashboard() {
  const { user } = useAuth()
  const [completeness, setCompleteness] = useState(null)
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => {
    api.get('/profile/completeness').then(setCompleteness).catch(() => {})
    api.get('/dashboard').then(setData).catch((err) => setError(errorOf(err).message))
  }, [])

  const tracked = data ? Object.values(data.applicationStats).reduce((a, b) => a + b, 0) : 0
  const inProgress = data ? tracked - data.applicationStats.ACCEPTED - data.applicationStats.REJECTED : 0

  return (
    <section className="flex flex-col gap-6">
      <h1 className="text-2xl font-semibold">{user.name}님, 안녕하세요</h1>
      <Alert>{error}</Alert>

      {data && (
        <dl className="grid grid-cols-2 gap-3 lg:grid-cols-4">
          <Stat label="평균 매칭 점수" value={data.avgScore ?? '—'} note={data.matchCount ? `진행 중 공고 ${data.matchCount}건 기준` : '채점할 공고 없음'} />
          <Stat label="최근 7일 신규 공고" value={data.newJobs} note={<Link to="/jobs" className="text-signal">공고 검색</Link>} />
          <Stat label="관심·지원 진행 중" value={inProgress}note={<Link to="/applications" className="text-signal">지원 현황</Link>} />
          <Stat label="서류 합격 이상" value={data.applicationStats.DOCUMENT_PASSED + data.applicationStats.INTERVIEWING + data.applicationStats.ACCEPTED} note="서류 합격·면접·최종 합격" />
        </dl>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <div className={panel}>
          <CompletenessMeter data={completeness} />
          <Link to="/profile" className="mt-4 inline-block text-sm font-semibold text-signal">프로필 채우기</Link>
        </div>

        {data && (
          <div className={panel}>
            <h2 className="font-semibold">지원 현황</h2>
            {tracked === 0 ? (
              <Empty>공고 상세에서 "관심 등록"을 누르면 단계별로 모아 볼 수 있어요.</Empty>
            ) : <Funnel stats={data.applicationStats} />}
          </div>
        )}

        {data && (
          <div className={panel}>
            <div className="flex items-baseline justify-between">
              <h2 className="font-semibold">추천 공고 TOP 10</h2>
              <Link to="/matches" className="text-sm text-signal">전체 보기</Link>
            </div>
            {data.topMatches.length === 0 ? (
              <Empty><Link to="/sources" className="text-signal">수집 상태</Link>에서 공고를 모으고 <Link to="/profile" className="text-signal">프로필</Link>에 기술을 채우면 추천이 계산됩니다.</Empty>
            ) : (
              <ol className="mt-3 divide-y divide-line">
                {data.topMatches.map((m) => (
                  <li key={m.jobId} className="grid grid-cols-[64px_1fr_auto] items-center gap-3 py-2.5">
                    <Score value={m.score} />
                    <div className="min-w-0">
                      <Link to={`/jobs/${m.jobId}`} className="block truncate font-semibold hover:text-signal">{m.title}</Link>
                      <p className="truncate text-sm text-ink-muted">{m.companyName}</p>
                    </div>
                    <Deadline date={m.deadlineAt} />
                  </li>
                ))}
              </ol>
            )}
          </div>
        )}

        {data && (
          <div className={panel}>
            <h2 className="font-semibold">마감 임박 <span className="text-sm font-normal text-ink-muted">7일 이내</span></h2>
            {data.closingSoon.length === 0 ? (
              <Empty>7일 안에 마감되는 진행 중 공고가 없어요.</Empty>
            ) : (
              <ol className="mt-3 divide-y divide-line">
                {data.closingSoon.map((j) => (
                  <li key={j.id} className="grid grid-cols-[72px_1fr] items-center gap-3 py-2.5">
                    <Deadline date={j.deadlineAt} />
                    <div className="min-w-0">
                      <Link to={`/jobs/${j.id}`} className="block truncate font-semibold hover:text-signal">{j.title}</Link>
                      <p className="truncate text-sm text-ink-muted">{j.companyName}</p>
                    </div>
                  </li>
                ))}
              </ol>
            )}
            {data.interestCompanies.length > 0 && (
              <p className="mt-4 border-t border-line pt-3 text-sm text-ink-muted">
                관심 기업: {data.interestCompanies.map((c) => `${c.name} ${c.count}`).join(' · ')}
              </p>
            )}
          </div>
        )}
      </div>
    </section>
  )
}

function Stat({ label, value, note }) {
  return (
    <div className="rounded-panel border border-line bg-surface p-4">
      <dt className="text-sm text-ink-muted">{label}</dt>
      <dd className="mt-1 text-[32px] font-semibold leading-none tabular-nums">{value}</dd>
      <dd className="mt-2 text-sm text-ink-muted">{note}</dd>
    </div>
  )
}

function Empty({ children }) {
  return <p className="mt-2 text-ink-muted">{children}</p>
}

/** One series, pipeline order, values labelled directly; 불합격 in grey, apart from the pipeline. */
function Funnel({ stats }) {
  const [asTable, setAsTable] = useState(false)
  const max = Math.max(1, ...Object.values(stats))
  return (
    <div className="mt-3">
      {asTable ? (
        <table className="w-full text-sm">
          <thead><tr className="text-left text-ink-muted"><th className="font-normal">단계</th><th className="text-right font-normal">건수</th></tr></thead>
          <tbody>{STATUSES.map(([k, label]) => <tr key={k} className="border-t border-line"><td className="py-1">{label}</td><td className="text-right tabular-nums">{stats[k]}</td></tr>)}</tbody>
        </table>
      ) : (
        <dl className="flex flex-col gap-0.5">
          {STATUSES.map(([k, label]) => (
            <div key={k} className={`grid grid-cols-[72px_1fr_32px] items-center gap-3 text-sm ${k === 'REJECTED' ? 'mt-2' : ''}`} title={`${label} ${stats[k]}건`}>
              <dt className="text-ink-muted">{label}</dt>
              <dd className="h-4">
                {stats[k] > 0 && <div className={`h-full rounded-r-[4px] ${k === 'REJECTED' ? 'bg-ink-muted/40' : 'bg-signal'}`} style={{ width: `${(stats[k] / max) * 100}%` }} />}
              </dd>
              <dd className="text-right tabular-nums">{stats[k]}</dd>
            </div>
          ))}
        </dl>
      )}
      <button className="mt-3 text-sm text-signal" onClick={() => setAsTable(!asTable)}>{asTable ? '막대로 보기' : '표로 보기'}</button>
    </div>
  )
}
