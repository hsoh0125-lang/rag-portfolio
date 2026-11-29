import os

import psycopg
from dotenv import load_dotenv
from pgvector.psycopg import register_vector
from sentence_transformers import SentenceTransformer

from chunker import split_text

load_dotenv()

SOURCE = "sample.txt"

with open(SOURCE, encoding="utf-8") as f:
    text = f.read()

chunks = split_text(text, chunk_size=200, overlap=40)

model = SentenceTransformer("dragonkue/multilingual-e5-small-ko-v2")
vectors = model.encode(
    [f"passage: {c}" for c in chunks],
    normalize_embeddings=True,
)

with psycopg.connect(
    host="localhost",
    port=5432,
    dbname="postgres",
    user=os.environ["DB_USER"],
    password=os.environ["DB_PASSWORD"],
) as conn:
    register_vector(conn)
    conn.execute("DELETE FROM document_chunks WHERE source = %s", (SOURCE,))
    for i, (chunk, vec) in enumerate(zip(chunks, vectors)):
        conn.execute(
            "INSERT INTO document_chunks (source, chunk_index, content, embedding) "
            "VALUES (%s, %s, %s, %s)",
            (SOURCE, i, chunk, vec),
        )

print(f"{len(chunks)}개 chunk 저장 완료")
