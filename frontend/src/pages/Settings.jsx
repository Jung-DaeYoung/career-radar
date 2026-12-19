import { useEffect, useState } from 'react'
import { api, errorOf } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { Alert, Button, Field } from '../components/ui'

export default function Settings() {
  const { user, logout } = useAuth()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [ai, setAi] = useState(null)
  const [aiError, setAiError] = useState('')

  useEffect(() => { api.get('/settings').then(setAi).catch((err) => setAiError(errorOf(err).message)) }, [])

  async function setConsent(aiConsent) {
    setAiError('')
    try {
      setAi(await api.put('/settings', { aiConsent }))
    } catch (err) {
      setAiError(errorOf(err).message)
    }
  }

  async function onDelete(e) {
    e.preventDefault()
    const password = new FormData(e.currentTarget).get('password')
    setBusy(true)
    setError('')
    try {
      await api.delete('/auth/me', { data: { password } })
      logout()
    } catch (err) {
      setError(errorOf(err).message)
      setBusy(false)
    }
  }

  return (
    <section className="max-w-xl">
      <h1 className="text-2xl font-semibold">설정</h1>

      <div className="mt-6 rounded-panel border border-line bg-surface p-6">
        <h2 className="font-semibold">계정</h2>
        <dl className="mt-3 grid grid-cols-[80px_1fr] gap-y-2 text-[15px]">
          <dt className="text-ink-muted">이름</dt><dd>{user.name}</dd>
          <dt className="text-ink-muted">이메일</dt><dd>{user.email}</dd>
        </dl>
      </div>

      <div className="mt-6 rounded-panel border border-line bg-surface p-6">
        <h2 className="font-semibold">AI 분석</h2>
        <p className="mt-1 text-sm text-ink-muted">
          동의하면 'AI 추천 근거 만들기'를 누를 때 보유 기술·숙련도, 프로젝트 이름·기술·역할, 경험 유형·제목, 희망 직무·지역이
          Google Gemini API로 전송됩니다. 이름·연락처·이메일·학교는 보내지 않습니다. 매칭 점수는 AI 없이 계산됩니다.
        </p>
        <p className="mt-2 text-sm text-ink-muted">Gemini 무료 등급을 쓰는 경우 Google이 입력 내용을 제품 개선에 사용할 수 있습니다.</p>
        {ai && (
          <div className="mt-4 flex flex-col gap-3">
            <label className="flex items-center gap-2 text-[15px]">
              <input type="checkbox" checked={ai.aiConsent} onChange={(e) => setConsent(e.target.checked)} />
              AI 분석에 동의합니다
            </label>
            {ai.aiConsent && <p className="text-sm text-ink-muted">동의를 해제하면 저장된 AI 추천 근거가 모두 삭제됩니다.</p>}
            {!ai.aiConfigured && <p className="text-sm text-ink-muted">서버에 Gemini API 키가 없어 지금은 AI 기능이 동작하지 않습니다.</p>}
          </div>
        )}
        <div className="mt-3"><Alert>{aiError}</Alert></div>
      </div>

      <div className="mt-6 rounded-panel border border-critical/40 bg-surface p-6">
        <h2 className="font-semibold">계정 삭제</h2>
        <p className="mt-1 text-sm text-ink-muted">계정과 입력한 모든 정보가 즉시 삭제되며 되돌릴 수 없습니다.</p>
        <form onSubmit={onDelete} className="mt-4 flex flex-col gap-4">
          <Field id="delete-password" name="password" type="password" label="비밀번호 확인" autoComplete="current-password" required />
          <Alert>{error}</Alert>
          <Button type="submit" variant="danger" disabled={busy} className="self-start">계정 삭제</Button>
        </form>
      </div>
    </section>
  )
}
