import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { api, errorOf } from '../api/client'
import { Alert, Button, Field } from '../components/ui'
import AuthCard from './AuthCard'

export default function Signup() {
  const navigate = useNavigate()
  const [error, setError] = useState({ message: '', fields: {} })
  const [busy, setBusy] = useState(false)

  async function onSubmit(e) {
    e.preventDefault()
    const body = Object.fromEntries(new FormData(e.currentTarget))
    setBusy(true)
    setError({ message: '', fields: {} })
    try {
      await api.post('/auth/signup', body)
      navigate('/login', { state: { signedUp: true } })
    } catch (err) {
      setError(errorOf(err))
    } finally {
      setBusy(false)
    }
  }

  const f = error.fields
  return (
    <AuthCard title="회원가입">
      <form onSubmit={onSubmit} className="flex flex-col gap-4" noValidate>
        <Field id="name" name="name" label="이름" autoComplete="name" error={f.name} />
        <Field id="email" name="email" type="email" label="이메일" autoComplete="email" error={f.email} />
        <Field id="password" name="password" type="password" label="비밀번호 (8자 이상)" autoComplete="new-password" error={f.password} />
        <Alert>{Object.keys(f).length ? '' : error.message}</Alert>
        <Button type="submit" disabled={busy}>{busy ? '가입 중…' : '가입하기'}</Button>
      </form>
      <p className="mt-4 text-sm text-ink-muted">
        이미 계정이 있나요? <Link to="/login" className="font-semibold text-signal">로그인</Link>
      </p>
    </AuthCard>
  )
}
