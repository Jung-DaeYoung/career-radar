import { useAuth } from '../auth/AuthContext'

export default function Dashboard() {
  const { user } = useAuth()
  return (
    <section>
      <h1 className="text-2xl font-semibold">{user.name}님, 안녕하세요</h1>
      <div className="mt-6 rounded-panel border border-line bg-surface p-6">
        <p className="font-semibold">아직 추천할 공고가 없어요</p>
        <p className="mt-1 text-ink-muted">
          취업 프로필과 공고 수집 기능이 준비되면 이곳에 맞춤 추천 공고, 마감 임박 공고, 지원 현황이 표시됩니다.
        </p>
      </div>
    </section>
  )
}
