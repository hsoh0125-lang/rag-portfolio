import io

import anthropic
import psycopg
from fastapi import FastAPI, File, HTTPException, UploadFile
from pydantic import BaseModel, ConfigDict, Field
from pypdf import PdfReader

from rag import answer
from ingest import ingest_text, list_sources

app = FastAPI()


class AskRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)
    question: str = Field(min_length=1, max_length=500)


@app.get("/hello")
def hello():
    return {"message": "hello"}


@app.post("/ask")
def ask(request: AskRequest):
    try:
        text, rows = answer(request.question)
    except anthropic.APIError as e:
        print("LLM 오류:", type(e).__name__, getattr(e, "status_code", None), getattr(e, "message", ""))
        raise HTTPException(status_code=502, detail="LLM 호출에 실패했어요")
    except psycopg.Error as e:
        print("DB 오류:", type(e).__name__)
        raise HTTPException(status_code=503, detail="검색 DB에 연결하지 못했어요")

    sources = [
        {"source": r[3], "chunk_index": r[0], "score": round(float(r[2]), 4), "content": r[1]}
        for r in rows
    ]
    return {"answer": text, "sources": sources}


class IngestRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)
    source: str = Field(min_length=1, max_length=200)
    text: str = Field(min_length=1, max_length=50000)


@app.post("/ingest")
def ingest(request: IngestRequest):
    try:
        count = ingest_text(request.source, request.text)
    except psycopg.Error as e:
        print("DB 오류:", type(e).__name__)
        raise HTTPException(status_code=503, detail="DB에 저장하지 못했어요")
    return {"source": request.source, "chunks": count}


MAX_PDF_BYTES = 10 * 1024 * 1024
MAX_PDF_CHARS = 100000


@app.post("/ingest/pdf")
def ingest_pdf(file: UploadFile = File(...)):
    filename = (file.filename or "").replace("\\", "/").split("/")[-1][:200]
    if not filename.lower().endswith(".pdf"):
        raise HTTPException(status_code=400, detail="PDF 파일만 올릴 수 있어요")

    data = file.file.read(MAX_PDF_BYTES + 1)
    if len(data) > MAX_PDF_BYTES:
        raise HTTPException(status_code=413, detail="파일이 너무 커요 (최대 10MB)")

    try:
        reader = PdfReader(io.BytesIO(data))
        text = "\n".join((page.extract_text() or "") for page in reader.pages).strip()
    except Exception as e:
        print("PDF 오류:", type(e).__name__)
        raise HTTPException(status_code=400, detail="PDF를 읽지 못했어요")

    if not text:
        raise HTTPException(
            status_code=422,
            detail="PDF에서 글자를 찾지 못했어요 (스캔한 이미지 PDF일 수 있어요)",
        )
    if len(text) > MAX_PDF_CHARS:
        raise HTTPException(status_code=413, detail="글자가 너무 많아요 (최대 10만 자)")

    try:
        count = ingest_text(filename, text)
    except psycopg.Error as e:
        print("DB 오류:", type(e).__name__)
        raise HTTPException(status_code=503, detail="DB에 저장하지 못했어요")

    return {"source": filename, "pages": len(reader.pages), "chunks": count}


@app.get("/sources")
def sources():
    try:
        return list_sources()
    except psycopg.Error as e:
        print("DB 오류:", type(e).__name__)
        raise HTTPException(status_code=503, detail="DB에서 목록을 가져오지 못했어요")
