/**
 * Renders fields from a config. Field types: text, textarea, date, number, select, tags, checks.
 * tags are edited as "a, b, c" text and sent as arrays (see toPayload).
 */
const inputClass = 'w-full rounded-control border border-line bg-surface px-3 text-[15px] aria-invalid:border-critical'

export function FormFields({ fields, values, errors = {}, onChange, idPrefix }) {
  return fields.map((f) => {
    const id = `${idPrefix}-${f.name}`
    const error = errors[f.name]
    const common = {
      id,
      name: f.name,
      'aria-invalid': Boolean(error),
      'aria-describedby': error ? `${id}-error` : undefined,
    }
    const set = (v) => onChange({ ...values, [f.name]: v })
    const value = values[f.name] ?? ''

    let control
    if (f.type === 'textarea') {
      control = <textarea {...common} rows={3} value={value} onChange={(e) => set(e.target.value)} className={`${inputClass} py-2`} />
    } else if (f.type === 'select') {
      control = (
        <select {...common} value={value} onChange={(e) => set(e.target.value)} className={`${inputClass} h-10`}>
          <option value="">선택</option>
          {Object.entries(f.options).map(([k, label]) => <option key={k} value={k}>{label}</option>)}
        </select>
      )
    } else if (f.type === 'checks') {
      const selected = values[f.name] ?? []
      control = (
        <div className="flex flex-wrap gap-x-4 gap-y-2" role="group" aria-labelledby={`${id}-label`}>
          {f.options.map((o) => (
            <label key={o} className="flex items-center gap-1.5 text-[15px]">
              <input type="checkbox" checked={selected.includes(o)}
                onChange={(e) => set(e.target.checked ? [...selected, o] : selected.filter((x) => x !== o))} />
              {o}
            </label>
          ))}
        </div>
      )
    } else {
      control = (
        <input {...common} type={f.type === 'tags' ? 'text' : f.type} value={value}
          step={f.step} min={f.min} max={f.max}
          onChange={(e) => set(e.target.value)} className={`${inputClass} h-10`} />
      )
    }

    return (
      <div key={f.name} className={`flex flex-col gap-1.5 ${f.wide ? 'sm:col-span-2' : ''}`}>
        <label id={`${id}-label`} htmlFor={f.type === 'checks' ? undefined : id} className="text-sm font-semibold">
          {f.label}{f.required && <span className="text-critical"> *</span>}
        </label>
        {control}
        {f.hint && !error && <p className="text-sm text-ink-muted">{f.hint}</p>}
        {error && <p id={`${id}-error`} className="text-sm text-critical">{error}</p>}
      </div>
    )
  })
}

/** API item → form values */
export function toValues(fields, item = {}) {
  const v = {}
  for (const f of fields) {
    const x = item[f.name]
    v[f.name] = f.type === 'tags' ? (x ?? []).join(', ') : f.type === 'checks' ? (x ?? []) : (x ?? '')
  }
  return v
}

/** form values → API payload ('' → null, tags → array, numbers → Number) */
export function toPayload(fields, values) {
  const out = {}
  for (const f of fields) {
    const x = values[f.name]
    if (f.type === 'tags') out[f.name] = String(x ?? '').split(',').map((s) => s.trim()).filter(Boolean)
    else if (f.type === 'checks') out[f.name] = x ?? []
    else if (x === '' || x == null) out[f.name] = null
    else out[f.name] = f.type === 'number' ? Number(x) : x
  }
  return out
}
