export function Field({ label, error, id, ...props }) {
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-sm font-semibold">{label}</label>
      <input
        id={id}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? `${id}-error` : undefined}
        className="h-10 rounded-control border border-line bg-surface px-3 text-[15px] aria-invalid:border-critical"
        {...props}
      />
      {error && <p id={`${id}-error`} className="text-sm text-critical">{error}</p>}
    </div>
  )
}

export function Button({ variant = 'primary', className = '', ...props }) {
  const styles = {
    primary: 'bg-signal text-white hover:bg-signal-strong',
    ghost: 'border border-line hover:bg-canvas',
    danger: 'bg-critical text-white hover:opacity-90',
  }
  return (
    <button
      className={`h-10 rounded-control px-4 text-[15px] font-semibold transition-colors duration-150 disabled:opacity-50 ${styles[variant]} ${className}`}
      {...props}
    />
  )
}

export function Alert({ children }) {
  if (!children) return null
  return <p role="alert" className="rounded-control border border-critical/40 bg-critical/10 px-3 py-2 text-sm text-critical">{children}</p>
}
