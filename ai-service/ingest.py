import os

import psycopg
from pgvector.psycopg import register_vector

from chunker import split_text
from rag import model


def ingest_text(source, text, chunk_size=200, overlap=40):
    chunks = split_text(text, chunk_size=chunk_size, overlap=overlap)
    vectors = model.encode(
        [f"passage: {c}" for c in chunks],
        normalize_embeddings=True,
    )

    with psycopg.connect(
        host=os.environ.get("DB_HOST", "localhost"),
        port=5432,
        dbname="postgres",
        user=os.environ["DB_USER"],
        password=os.environ["DB_PASSWORD"],
    ) as conn:
        register_vector(conn)
        conn.execute("DELETE FROM document_chunks WHERE source = %s", (source,))
        for i, (chunk, vec) in enumerate(zip(chunks, vectors)):
            conn.execute(
                "INSERT INTO document_chunks (source, chunk_index, content, embedding) "
                "VALUES (%s, %s, %s, %s)",
                (source, i, chunk, vec),
            )

    return len(chunks)


def list_sources():
    with psycopg.connect(
        host=os.environ.get("DB_HOST", "localhost"),
        port=5432,
        dbname="postgres",
        user=os.environ["DB_USER"],
        password=os.environ["DB_PASSWORD"],
    ) as conn:
        rows = conn.execute(
            "SELECT source, count(*) FROM document_chunks "
            "GROUP BY source ORDER BY source"
        ).fetchall()
    return [{"source": r[0], "chunks": r[1]} for r in rows]
