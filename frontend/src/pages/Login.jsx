import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { errorOf } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { Alert, Button, Field } from '../components/ui'
import AuthCard from './AuthCard'

export default function Login() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function onSubmit(e) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    setBusy(true)
    setError('')
    try {
      await login(form.get('email'), form.get('password'))
      navigate('/', { replace: true })
    } catch (err) {
      setError(errorOf(err).message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthCard title="로그인">
      {location.state?.signedUp && <p className="mb-4 text-sm text-signal">가입이 완료되었습니다. 로그인해 주세요.</p>}
      <form onSubmit={onSubmit} className="flex flex-col gap-4">
        <Field id="email" name="email" type="email" label="이메일" autoComplete="email" required />
        <Field id="password" name="password" type="password" label="비밀번호" autoComplete="current-password" required />
        <Alert>{error}</Alert>
        <Button type="submit" disabled={busy}>{busy ? '로그인 중…' : '로그인'}</Button>
      </form>
      <p className="mt-4 text-sm text-ink-muted">
        계정이 없나요? <Link to="/signup" className="font-semibold text-signal">회원가입</Link>
      </p>
    </AuthCard>
  )
}
