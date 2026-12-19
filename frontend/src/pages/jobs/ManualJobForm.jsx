import { useState } from 'react'
import { api } from '../../api/client'
import { FormFields, toValues } from '../../components/FormFields'
import { Alert, Button } from '../../components/ui'
import { useFormSubmit } from '../profile/useForm'

export const manualFields = [
  { name: 'url', label: '공고 주소', type: 'url', required: true, wide: true, hint: '원티드·잡코리아 등 API가 없는 사이트의 공고. 서버는 이 주소에 접속하지 않습니다.' },
  { name: 'companyName', label: '회사명', type: 'text', required: true },
  { name: 'title', label: '공고 제목', type: 'text', required: true },
  { name: 'deadlineAt', label: '마감일', type: 'date' },
  { name: 'region', label: '근무 지역', type: 'text' },
  { name: 'employmentType', label: '고용 형태', type: 'text' },
  { name: 'careerRequirement', label: '경력 조건', type: 'text', hint: '예: 신입, 경력 3년 이상' },
  { name: 'body', label: '공고 본문 (선택)', type: 'textarea', wide: true, hint: '원문 페이지의 본문을 복사해 붙여넣으면 AI가 요구조건을 뽑아 점수에 반영합니다. 서버가 원문을 가져오지는 않습니다.' },
]

export default function ManualJobForm({ job, onSaved, onCancel }) {
  const [values, setValues] = useState(() => toValues(manualFields, job))
  const { errors, message, busy, submit } = useFormSubmit(manualFields)

  async function onSubmit(e) {
    e.preventDefault()
    try {
      onSaved(await submit(values, (body) => (job ? api.put(`/jobs/manual/${job.id}`, body) : api.post('/jobs/manual', body))))
    } catch { /* shown in form */ }
  }

  return (
    <form onSubmit={onSubmit} noValidate className="rounded-panel border border-line bg-surface p-6">
      <h2 className="text-lg font-semibold">{job ? '저장한 공고 수정' : '공고 링크 저장'}</h2>
      <div className="mt-4 grid gap-4 sm:grid-cols-2">
        <FormFields fields={manualFields} values={values} errors={errors} onChange={setValues} idPrefix="manual" />
      </div>
      <div className="mt-4"><Alert>{message}</Alert></div>
      <div className="mt-4 flex gap-2">
        <Button type="submit" disabled={busy}>{job ? '변경 저장' : '저장'}</Button>
        <Button type="button" variant="ghost" onClick={onCancel}>취소</Button>
      </div>
    </form>
  )
}
