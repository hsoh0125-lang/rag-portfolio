import { useEffect, useState } from 'react'

function SourceList({ refreshKey }) {
  const [sources, setSources] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    let ignore = false
    async function load() {
      try {
        const res = await fetch('/api/sources')
        const data = await res.json()
        if (ignore) return
        if (!res.ok) {
          setError(data.message || '목록을 불러오지 못했습니다.')
        } else {
          setError('')
          setSources(data)
        }
      } catch {
        if (!ignore) setError('서버에 연결할 수 없습니다.')
      }
    }
    load()
    return () => {
      ignore = true
    }
  }, [refreshKey])

  return (
    <div className="sources">
      <h3>올린 문서 ({sources.length}개)</h3>
      {error && <p className="error">{error}</p>}
      {!error && sources.length === 0 && (
        <p className="hint">아직 올린 문서가 없습니다.</p>
      )}
      <ul>
        {sources.map((s) => (
          <li key={s.source}>
            <span>{s.source}</span>
            <span className="count">{s.chunks}조각</span>
          </li>
        ))}
      </ul>
    </div>
  )
}

export default SourceList
