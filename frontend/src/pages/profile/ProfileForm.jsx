import { useEffect, useState } from 'react'
import { api, errorOf } from '../../api/client'
import { useAuth } from '../../auth/AuthContext'
import { FormFields, toValues } from '../../components/FormFields'
import { Alert, Button } from '../../components/ui'
import { profileFields } from './fields'
import { useFormSubmit } from './useForm'

export default function ProfileForm({ onChange }) {
  const { refreshUser } = useAuth()
  const [email, setEmail] = useState('')
  const [values, setValues] = useState(null)
  const [saved, setSaved] = useState(false)
  const [loadError, setLoadError] = useState('')
  const { errors, message, busy, submit } = useFormSubmit(profileFields)

  useEffect(() => {
    api.get('/profile').then((d) => {
      setEmail(d.email)
      setValues(toValues(profileFields, { name: d.name, ...d.profile }))
    }).catch((err) => setLoadError(errorOf(err).message))
  }, [])

  async function onSubmit(e) {
    e.preventDefault()
    setSaved(false)
    try {
      await submit(values, (body) => api.put('/profile', body))
      setSaved(true)
      refreshUser()
      onChange()
    } catch { /* errors shown in form */ }
  }

  if (loadError) {
    return (
      <section id="basic" className="rounded-panel border border-line bg-surface p-6">
        <h2 className="text-lg font-semibold">기본 정보·희망 조건</h2>
        <div className="mt-3"><Alert>{loadError}</Alert></div>
      </section>
    )
  }
  if (!values) return null
  return (
    <section id="basic" className="scroll-mt-6 rounded-panel border border-line bg-surface p-6">
      <h2 className="text-lg font-semibold">기본 정보·희망 조건</h2>
      <p className="mt-1 text-sm text-ink-muted">이메일 {email}</p>
      <form onSubmit={onSubmit} className="mt-4" noValidate>
        <div id="preferences" className="grid scroll-mt-6 gap-4 sm:grid-cols-2">
          <FormFields fields={profileFields} values={values} errors={errors} onChange={(v) => { setValues(v); setSaved(false) }} idPrefix="profile" />
        </div>
        <div className="mt-4"><Alert>{message}</Alert></div>
        <div className="mt-4 flex items-center gap-3">
          <Button type="submit" disabled={busy}>변경 저장</Button>
          {saved && <span role="status" className="text-sm text-signal">저장했습니다.</span>}
        </div>
      </form>
    </section>
  )
}
