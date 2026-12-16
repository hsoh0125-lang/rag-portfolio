import { useState } from 'react'

function UploadForm({ onUploaded }) {
  const [file, setFile] = useState(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    if (!file) {
      setError('PDF 파일을 먼저 선택해 주세요.')
      return
    }
    setLoading(true)
    setError('')
    setMessage('')
    try {
      const formData = new FormData()
      formData.append('file', file)
      const res = await fetch('/api/ingest/pdf', { method: 'POST', body: formData })
      const data = await res.json()
      if (!res.ok) {
        setError(data.message || '업로드에 실패했습니다.')
      } else {
        setMessage(`${data.source} 저장 완료 (${data.pages}쪽, ${data.chunks}조각)`)
        if (onUploaded) onUploaded()
      }
    } catch {
      setError('서버에 연결할 수 없습니다.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <section className="upload">
      <h2>문서 올리기</h2>
      <form onSubmit={handleSubmit}>
        <input
          type="file"
          accept="application/pdf"
          onChange={(e) => setFile(e.target.files[0] || null)}
        />
        <button type="submit" disabled={loading}>
          {loading ? '올리는 중...' : '올리기'}
        </button>
      </form>
      <p className="hint">올린 문서는 저장되고, 질문할 때 관련 부분이 AI에 전달돼요. 개인정보나 기밀 문서는 올리지 마세요.</p>
      {message && <p className="success">{message}</p>}
      {error && <p className="error">{error}</p>}
    </section>
  )
}

export default UploadForm
