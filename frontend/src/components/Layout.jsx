import { useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router'
import { useAuth } from '../auth/AuthContext'

const NAV = [
  { to: '/', label: '대시보드', short: '홈', end: true },
  { to: '/matches', label: '추천 공고', short: '추천' },
  { to: '/jobs', label: '공고 검색', short: '검색' },
  { to: '/applications', label: '지원 현황', short: '지원' },
  { to: '/profile', label: '취업 프로필', short: '프로필' },
  { to: '/sources', label: '수집 상태' },
  { to: '/settings', label: '설정' },
]

function useTheme() {
  const [theme, setTheme] = useState(document.documentElement.dataset.theme)
  const toggle = () => {
    const next = theme === 'dark' ? 'light' : 'dark'
    document.documentElement.dataset.theme = next
    localStorage.setItem('theme', next)
    setTheme(next)
  }
  return [theme, toggle]
}

const linkClass = ({ isActive }) =>
  `block rounded-control px-3 py-2 text-[15px] ${isActive ? 'bg-signal/10 font-semibold text-signal' : 'text-ink-muted hover:text-ink'}`

export default function Layout() {
  const { user, logout } = useAuth()
  const [theme, toggleTheme] = useTheme()
  const { pathname } = useLocation()
  const more = NAV.some((n) => !n.short && pathname.startsWith(n.to))

  return (
    <div className="min-h-dvh md:grid md:grid-cols-[220px_1fr]">
      <aside className="hidden border-r border-line bg-canvas p-4 md:block">
        <p className="mb-6 px-3 text-lg font-semibold">Career Radar</p>
        <nav aria-label="주요 메뉴" className="flex flex-col gap-1">
          {NAV.map((n) => <NavLink key={n.to} to={n.to} end={n.end} className={linkClass}>{n.label}</NavLink>)}
        </nav>
      </aside>

      <div className="flex min-w-0 flex-col pb-16 md:pb-0">
        <header className="flex h-14 items-center justify-between border-b border-line bg-surface px-6">
          <span className="font-semibold md:invisible">Career Radar</span>
          <div className="flex items-center gap-4 text-sm">
            <button onClick={toggleTheme} className="text-ink-muted hover:text-ink" aria-label="테마 전환">
              {theme === 'dark' ? '라이트 모드' : '다크 모드'}
            </button>
            <span className="hidden text-ink-muted sm:inline">{user?.name}</span>
            <button onClick={logout} className="text-ink-muted hover:text-ink">로그아웃</button>
          </div>
        </header>
        <main className="mx-auto w-full max-w-[1200px] p-6">
          <Outlet />
        </main>
      </div>

      {/* mobile: 5 tabs + 더보기 for the rest */}
      <nav aria-label="주요 메뉴" className="fixed inset-x-0 bottom-0 flex border-t border-line bg-surface md:hidden">
        {NAV.filter((n) => n.short).map((n) => (
          <NavLink key={n.to} to={n.to} end={n.end}
            className={({ isActive }) => `flex-1 py-3 text-center text-sm ${isActive ? 'font-semibold text-signal' : 'text-ink-muted'}`}>
            {n.short}
          </NavLink>
        ))}
        {/* keyed by path: remounts (closed) after each navigation */}
        <details key={pathname} className="relative flex-1">
          <summary className={`cursor-pointer list-none py-3 [&::-webkit-details-marker]:hidden text-center text-sm ${more ? 'font-semibold text-signal' : 'text-ink-muted'}`}>더보기</summary>
          <ul className="absolute bottom-full right-2 mb-2 w-36 rounded-panel border border-line bg-surface py-1">
            {NAV.filter((n) => !n.short).map((n) => (
              <li key={n.to}><NavLink to={n.to} className={({ isActive }) => `block px-4 py-2.5 text-sm ${isActive ? 'font-semibold text-signal' : ''}`}>{n.label}</NavLink></li>
            ))}
          </ul>
        </details>
      </nav>
    </div>
  )
}
