import { useEffect, useState } from 'react'
import { api, errorOf } from '../../api/client'
import { FormFields, toValues } from '../../components/FormFields'
import { Alert, Button } from '../../components/ui'
import { useFormSubmit } from './useForm'

function ItemForm({ section, item, onSaved, onCancel }) {
  const [values, setValues] = useState(() => toValues(section.fields, item))
  const { errors, message, busy, submit } = useFormSubmit(section.fields)

  async function onSubmit(e) {
    e.preventDefault()
    try {
      const saved = await submit(values, (body) =>
        item ? api.put(`${section.path}/${item.id}`, body) : api.post(section.path, body))
      onSaved(saved)
    } catch { /* errors shown in form */ }
  }

  return (
    <form onSubmit={onSubmit} className="mt-3 rounded-panel border border-line bg-canvas p-4" noValidate>
      <div className="grid gap-4 sm:grid-cols-2">
        <FormFields fields={section.fields} values={values} errors={errors} onChange={setValues}
          idPrefix={`${section.key}-${item?.id ?? 'new'}`} />
      </div>
      <div className="mt-4"><Alert>{message}</Alert></div>
      <div className="mt-4 flex gap-2">
        <Button type="submit" disabled={busy}>{item ? '변경 저장' : '추가'}</Button>
        <Button type="button" variant="ghost" onClick={onCancel}>취소</Button>
      </div>
    </form>
  )
}

export default function ItemSection({ section, onChange }) {
  const [items, setItems] = useState(null)
  const [editing, setEditing] = useState(null) // item id, 'new', or null
  const [confirmDelete, setConfirmDelete] = useState(null)
  const [loadError, setLoadError] = useState('')

  useEffect(() => {
    api.get(section.path).then(setItems).catch(() => setLoadError('목록을 불러오지 못했습니다.'))
  }, [section.path])

  function saved(item) {
    setItems((prev) => {
      const list = prev ?? []
      return list.some((x) => x.id === item.id) ? list.map((x) => (x.id === item.id ? item : x)) : [...list, item]
    })
    setEditing(null)
    onChange()
  }

  async function remove(id) {
    setLoadError('')
    try {
      await api.delete(`${section.path}/${id}`)
      setItems((list) => list.filter((x) => x.id !== id))
      onChange()
    } catch (err) {
      setLoadError(errorOf(err).message)
    } finally {
      setConfirmDelete(null)
    }
  }

  return (
    <section id={section.key} className="scroll-mt-6 rounded-panel border border-line bg-surface p-6">
      <h2 className="text-lg font-semibold">{section.title}</h2>
      <Alert>{loadError}</Alert>
      {items && items.length === 0 && editing !== 'new' && (
        <p className="mt-2 text-ink-muted">아직 등록된 {section.title}이(가) 없습니다.</p>
      )}
      <ul className="mt-2 divide-y divide-line">
        {items?.map((item) => (
          <li key={item.id} className="py-3">
            {editing === item.id ? (
              <ItemForm section={section} item={item} onSaved={saved} onCancel={() => setEditing(null)} />
            ) : (
              <div className="flex items-start justify-between gap-4">
                <p className="min-w-0 break-words">{section.summary(item)}</p>
                <div className="flex shrink-0 gap-3 text-sm">
                  <button className="text-signal" onClick={() => setEditing(item.id)}>수정</button>
                  {confirmDelete === item.id ? (
                    <>
                      <button className="font-semibold text-critical" onClick={() => remove(item.id)}>삭제 확인</button>
                      <button className="text-ink-muted" onClick={() => setConfirmDelete(null)}>취소</button>
                    </>
                  ) : (
                    <button className="text-ink-muted hover:text-critical" onClick={() => setConfirmDelete(item.id)}>삭제</button>
                  )}
                </div>
              </div>
            )}
          </li>
        ))}
      </ul>
      {editing === 'new' ? (
        <ItemForm section={section} onSaved={saved} onCancel={() => setEditing(null)} />
      ) : (
        <Button variant="ghost" className="mt-3" onClick={() => setEditing('new')}>{section.title} 추가</Button>
      )}
    </section>
  )
}
