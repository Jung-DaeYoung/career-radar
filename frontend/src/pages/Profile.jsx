import { useCallback, useEffect, useState } from 'react'
import { useLocation } from 'react-router'
import { api } from '../api/client'
import CompletenessMeter from '../components/CompletenessMeter'
import ItemSection from './profile/ItemSection'
import ProfileForm from './profile/ProfileForm'
import { sections } from './profile/fields'

export default function Profile() {
  const [completeness, setCompleteness] = useState(null)
  const refresh = useCallback(() => { api.get('/profile/completeness').then(setCompleteness).catch(() => {}) }, [])
  useEffect(refresh, [refresh])

  // links like /profile#skills from the dashboard: sections render after data loads
  const { hash } = useLocation()
  useEffect(() => {
    if (hash && completeness) document.getElementById(hash.slice(1))?.scrollIntoView()
  }, [hash, completeness])

  return (
    <div className="lg:grid lg:grid-cols-[180px_1fr] lg:gap-8">
      <nav aria-label="프로필 섹션" className="hidden lg:block">
        <ul className="sticky top-6 flex flex-col gap-1 text-[15px]">
          {[{ key: 'basic', title: '기본 정보·희망 조건' }, ...sections].map((s) => (
            <li key={s.key}><a href={`#${s.key}`} className="block py-1 text-ink-muted hover:text-ink">{s.title}</a></li>
          ))}
        </ul>
      </nav>
      <div className="flex min-w-0 flex-col gap-6">
        <h1 className="text-2xl font-semibold">취업 프로필</h1>
        <div className="rounded-panel border border-line bg-surface p-6"><CompletenessMeter data={completeness} /></div>
        <ProfileForm onChange={refresh} />
        {sections.map((s) => <ItemSection key={s.key} section={s} onChange={refresh} />)}
      </div>
    </div>
  )
}
