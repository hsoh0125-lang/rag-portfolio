import os
import sys

import anthropic
import psycopg
from dotenv import load_dotenv
from pgvector.psycopg import register_vector
from sentence_transformers import SentenceTransformer

load_dotenv()

TOP_K = 3
MIN_SCORE = 0.5

model = SentenceTransformer("dragonkue/multilingual-e5-small-ko-v2")
client = anthropic.Anthropic()

def retrieve(question):
    query_vec = model.encode(f"query: {question}", normalize_embeddings=True)
    with psycopg.connect(
        host=os.environ.get("DB_HOST", "localhost"),
        port=5432,
        dbname="postgres",
        user=os.environ["DB_USER"],
        password=os.environ["DB_PASSWORD"],
    ) as conn:
        register_vector(conn)
        return conn.execute(
            "SELECT chunk_index, content, 1 - (embedding <=> %s) AS score, source "
            "FROM document_chunks "
            "ORDER BY embedding <=> %s "
            "LIMIT %s",
            (query_vec, query_vec, TOP_K),
        ).fetchall()


def answer(question):
    rows = [r for r in retrieve(question) if r[2] >= MIN_SCORE]
    if not rows:
        return "관련 문서를 찾지 못했습니다.", []

    context = "\n\n".join(f"[문서: {r[3]}, 조각 {r[0]}]\n{r[1]}" for r in rows)
    response = client.messages.create(
        model="claude-haiku-5-5",
        max_tokens=1000,
        system=(
            "아래 [문서] 내용만 근거로 한국어로 답하세요. "
            "문서에 없는 내용은 추측하지 말고 '문서에서 찾을 수 없습니다'라고 말하세요. 글자를 굵게 하는 별표(**)는 쓰지 마세요."
        ),
        messages=[
            {"role": "user", "content": f"[문서]\n{context}\n\n[질문]\n{question}"}
        ],
    )
    text = "".join(b.text for b in response.content if b.type == "text")
    text = text.replace("**", "")
    return text, rows


if __name__ == "__main__":
    question = sys.argv[1] if len(sys.argv) > 1 else "RAG는 어떤 방식이야?"
    text, rows = answer(question)
    print(f"질문: {question}\n")
    print(f"답변: {text}\n")
    for chunk_index, _, score, source in rows:
        print(f"근거: {source} / chunk {chunk_index} (점수 {score:.4f})")
