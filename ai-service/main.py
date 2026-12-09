import anthropic
import psycopg
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, ConfigDict, Field

from rag import answer
from ingest import ingest_text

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
