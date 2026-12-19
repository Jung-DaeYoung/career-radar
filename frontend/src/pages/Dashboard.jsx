import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import CompletenessMeter from '../components/CompletenessMeter'

export default function Dashboard() {
  const { user } = useAuth()
  const [completeness, setCompleteness] = useState(null)
  useEffect(() => { api.get('/profile/completeness').then(setCompleteness).catch(() => {}) }, [])

  return (
    <section>
      <h1 className="text-2xl font-semibold">{user.name}님, 안녕하세요</h1>
      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <div className="rounded-panel border border-line bg-surface p-6">
          <CompletenessMeter data={completeness} />
          <Link to="/profile" className="mt-4 inline-block text-sm font-semibold text-signal">프로필 채우기</Link>
        </div>
        <div className="rounded-panel border border-line bg-surface p-6">
          <p className="font-semibold">아직 추천할 공고가 없어요</p>
          <p className="mt-1 text-ink-muted">
            공고 수집 기능이 준비되면 이곳에 맞춤 추천 공고, 마감 임박 공고, 지원 현황이 표시됩니다.
          </p>
        </div>
      </div>
    </section>
  )
}
