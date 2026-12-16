import { useState } from 'react'
import './App.css'
import UploadForm from './UploadForm'
import SourceList from './SourceList'
import ReactMarkdown from 'react-markdown'

function App() {
  const [refreshKey, setRefreshKey] = useState(0)
  const [question, setQuestion] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    if (!question.trim()) return
    setLoading(true)
    setError('')
    setResult(null)
    try {
      const res = await fetch('/api/ask', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ question }),
      })
      const data = await res.json()
      if (!res.ok) {
        setError(data.message || '요청에 실패했습니다.')
      } else {
        setResult(data)
      }
    } catch {
      setError('서버에 연결할 수 없습니다.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="container">
      <h1>문서 질의응답</h1>
      <UploadForm onUploaded={() => setRefreshKey((k) => k + 1)} />
      <SourceList refreshKey={refreshKey} />
      <h2>질문하기</h2>
      <form onSubmit={handleSubmit}>
        <input
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="문서에 대해 질문해 보세요"
          maxLength={500}
        />
        <button type="submit" disabled={loading}>
          {loading ? '찾는 중...' : '질문하기'}
        </button>
      </form>
      {error && <p className="error">{error}</p>}
      {result && (
        <section>
          <h2>답변</h2>
          <div className="answer">
            <ReactMarkdown>{result.answer}</ReactMarkdown>
          </div>
          <h3>근거</h3>
          {result.sources.length === 0 ? (
            <p>근거로 쓴 문서가 없습니다.</p>
          ) : (
            <ul>
              {result.sources.map((s) => (
                <li key={`${s.source}-${s.chunk_index}`}>
                  <strong>{s.source}</strong> · 조각 {s.chunk_index} · 점수 {s.score}
                  <p className="snippet">{s.content}</p>
                </li>
              ))}
            </ul>
          )}
        </section>
      )}
    </main>
  )
}

export default App
