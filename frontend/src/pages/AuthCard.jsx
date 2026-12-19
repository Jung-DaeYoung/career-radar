export default function AuthCard({ title, children }) {
  return (
    <main className="flex min-h-dvh items-center justify-center p-6">
      <div className="w-full max-w-sm">
        <p className="mb-2 text-sm font-semibold text-signal">Career Radar</p>
        <h1 className="mb-6 text-2xl font-semibold">{title}</h1>
        <div className="rounded-panel border border-line bg-surface p-6">{children}</div>
      </div>
    </main>
  )
}
