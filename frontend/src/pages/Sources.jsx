import { useCallback, useEffect, useState } from 'react'
import { api, errorOf } from '../api/client'
import { fmtDateTime } from '../components/jobs'
import { Alert, Button } from '../components/ui'

const STATUS = {
  OK: { text: '정상', cls: 'text-[#0a7d1a] dark:text-[#0aac23]', icon: '●' },
  ERROR: { text: '오류', cls: 'text-critical', icon: '▲' },
  NEVER_RUN: { text: '아직 수집 안 함', cls: 'text-ink-muted', icon: '○' },
  NOT_CONFIGURED: { text: 'API 키 필요', cls: 'text-ink-muted', icon: '○' },
}
const ACCESS = { API: '공식 API', PUBLIC_DATA: '공공 데이터', LINK_ONLY: '사용자 직접 저장', MOCK: '테스트 데이터' }
const RESULT = { SUCCESS: '성공', PARTIAL: '일부 성공', FAILED: '실패', SKIPPED: '건너뜀' }
const TRIGGER = { SCHEDULED: '자동', MANUAL: '수동' }
const KEY_ENV = { SARAMIN: 'SARAMIN_API_KEY', ROCKETPUNCH: 'ROCKETPUNCH_API_KEY' }

export default function Sources() {
  const [sources, setSources] = useState(null)
  const [runs, setRuns] = useState([])
  const [busy, setBusy] = useState(null)
  const [error, setError] = useState('')
  const [lastResult, setLastResult] = useState(null)

  const load = useCallback(() => {
    api.get('/sources').then(setSources).catch((err) => setError(errorOf(err).message))
    api.get('/crawl-runs').then((d) => setRuns(d.items)).catch(() => {})
  }, [])
  useEffect(load, [load])

  async function collect(code) {
    setBusy(code ?? 'ALL')
    setError('')
    setLastResult(null)
    try {
      setLastResult(await api.post('/collect', code ? { sources: [code] } : {}))
      load()
    } catch (err) {
      setError(errorOf(err).message)
    } finally {
      setBusy(null)
    }
  }

  const runnable = sources?.filter((s) => s.status !== 'NOT_CONFIGURED' && s.accessType !== 'LINK_ONLY') ?? []

  return (
    <section className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold">수집 상태</h1>
          <p className="mt-1 text-ink-muted">서버가 켜져 있으면 설정된 출처를 자동으로 수집합니다. 기본은 매일 7·13·19시이며 <code>COLLECT_CRON</code>으로 바꿀 수 있습니다.</p>
        </div>
        <Button onClick={() => collect(null)} disabled={busy !== null || runnable.length === 0}>
          {busy === 'ALL' ? '수집 중…' : '전체 수집'}
        </Button>
      </div>
      <Alert>{error}</Alert>
      {lastResult && (
        <p role="status" className="text-sm">
          {lastResult.length === 0 ? '실행할 수 있는 소스가 없습니다.' : lastResult.map((r) =>
            `${r.sourceCode}: ${RESULT[r.result]} (가져옴 ${r.fetchedCount}, 신규 ${r.createdCount}, 변경 ${r.updatedCount})`).join(' / ')}
        </p>
      )}

      <div className="overflow-x-auto rounded-panel border border-line bg-surface">
        <table className="w-full min-w-[720px] text-left text-[15px]">
          <thead className="border-b border-line text-sm text-ink-muted">
            <tr><th className="px-4 py-3 font-semibold">출처</th><th className="px-4 py-3 font-semibold">방식</th><th className="px-4 py-3 font-semibold">상태</th><th className="px-4 py-3 font-semibold">마지막 성공</th><th className="px-4 py-3 font-semibold">최근 실행</th><th className="px-4 py-3" /></tr>
          </thead>
          <tbody className="divide-y divide-line">
            {sources?.map((s) => {
              const st = STATUS[s.status] ?? STATUS.NEVER_RUN
              const canRun = s.status !== 'NOT_CONFIGURED' && s.accessType !== 'LINK_ONLY'
              return (
                <tr key={s.code} className="align-top">
                  <td className="px-4 py-3 font-semibold">{s.name}</td>
                  <td className="px-4 py-3">{ACCESS[s.accessType] ?? s.accessType}{s.dailyCallLimit && <span className="block text-sm text-ink-muted">하루 {s.dailyCallLimit}회</span>}</td>
                  <td className={`px-4 py-3 ${st.cls}`}>
                    <span aria-hidden="true">{st.icon} </span>{s.accessType === 'LINK_ONLY' ? '사용 가능' : st.text}
                    {s.status === 'NOT_CONFIGURED' && KEY_ENV[s.code] && (
                      <span className="block text-sm text-ink-muted"><code>.env</code>에 <code>{KEY_ENV[s.code]}</code>를 넣고 서버를 재시작하세요.</span>
                    )}
                  </td>
                  <td className="px-4 py-3">{fmtDateTime(s.lastSuccessAt)}</td>
                  <td className="px-4 py-3 text-sm">
                    {s.lastRun ? (
                      <>
                        {RESULT[s.lastRun.result]} · {fmtDateTime(s.lastRun.startedAt)} · {TRIGGER[s.lastRun.triggerType]}
                        <span className="block text-ink-muted">신규 {s.lastRun.createdCount} · 변경 {s.lastRun.updatedCount} · 호출 {s.lastRun.apiCalls}</span>
                        {s.lastRun.errorMessage && <span className="block text-critical">{s.lastRun.errorMessage}</span>}
                      </>
                    ) : '—'}
                  </td>
                  <td className="px-4 py-3 text-right">
                    {canRun && <Button variant="ghost" onClick={() => collect(s.code)} disabled={busy !== null}>{busy === s.code ? '수집 중…' : '지금 수집'}</Button>}
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>

      <div className="rounded-panel border border-line bg-surface">
        <h2 className="border-b border-line px-4 py-3 font-semibold">최근 수집 기록</h2>
        {runs.length === 0 ? <p className="p-4 text-ink-muted">아직 수집 기록이 없습니다.</p> : (
          <ul className="divide-y divide-line text-sm">
            {runs.map((r) => (
              <li key={r.id} className="flex flex-wrap gap-x-4 gap-y-1 px-4 py-3">
                <span className="w-36 text-ink-muted">{fmtDateTime(r.startedAt)}</span>
                <span className="w-24 font-semibold">{r.sourceCode}</span>
                <span className="w-10 text-ink-muted">{TRIGGER[r.triggerType]}</span>
                <span className="w-20">{RESULT[r.result]}</span>
                <span className="text-ink-muted">가져옴 {r.fetchedCount} · 신규 {r.createdCount} · 변경 {r.updatedCount} · 호출 {r.apiCalls} · 시도 {r.attempts}</span>
                {r.errorMessage && <span className="w-full text-critical">{r.errorMessage}</span>}
              </li>
            ))}
          </ul>
        )}
      </div>
    </section>
  )
}
