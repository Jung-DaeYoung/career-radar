import { useState } from 'react'
import { errorOf } from '../../api/client'
import { toPayload } from '../../components/FormFields'

/** Submit state shared by profile forms. Field errors not tied to a visible field go to `message`. */
export function useFormSubmit(fields) {
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(values, send) {
    setBusy(true)
    setErrors({})
    setMessage('')
    try {
      return await send(toPayload(fields, values))
    } catch (err) {
      const { message, fields: fe } = errorOf(err)
      const names = new Set(fields.map((f) => f.name))
      const known = Object.fromEntries(Object.entries(fe).filter(([k]) => names.has(k)))
      const other = Object.entries(fe).filter(([k]) => !names.has(k)).map(([, v]) => v)
      setErrors(known)
      setMessage(other.length ? other.join(' ') : Object.keys(known).length ? '' : message)
      throw err
    } finally {
      setBusy(false)
    }
  }

  return { errors, message, busy, submit }
}
