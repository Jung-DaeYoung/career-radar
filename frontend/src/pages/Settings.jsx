import { useState } from 'react'
import { api, errorOf } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { Alert, Button, Field } from '../components/ui'

export default function Settings() {
  const { user, logout } = useAuth()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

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
