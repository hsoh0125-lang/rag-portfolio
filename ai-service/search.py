import os
import sys

import psycopg
from dotenv import load_dotenv
from pgvector.psycopg import register_vector
from sentence_transformers import SentenceTransformer

load_dotenv()

question = sys.argv[1] if len(sys.argv) > 1 else "RAG는 어떤 방식이야?"
top_k = 3

model = SentenceTransformer("dragonkue/multilingual-e5-small-ko-v2")
query_vec = model.encode(f"query: {question}", normalize_embeddings=True)

with psycopg.connect(
    host="localhost",
    port=5432,
    dbname="postgres",
    user=os.environ["DB_USER"],
    password=os.environ["DB_PASSWORD"],
) as conn:
    register_vector(conn)
    rows = conn.execute(
        "SELECT chunk_index, content, 1 - (embedding <=> %s) AS score "
        "FROM document_chunks "
        "ORDER BY embedding <=> %s "
        "LIMIT %s",
        (query_vec, query_vec, top_k),
    ).fetchall()

print(f"질문: {question}\n")
for chunk_index, content, score in rows:
    print(f"[{score:.4f}] chunk {chunk_index}: {content[:60]}...")
