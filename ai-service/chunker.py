def split_text(text: str, chunk_size: int = 200, overlap: int = 40) -> list[str]:
    if chunk_size <= 0:
        raise ValueError("chunk_size는 1 이상이어야 해요")
    if overlap < 0 or overlap >= chunk_size:
        raise ValueError("overlap은 0 이상, chunk_size 미만이어야 해요")

    text = text.strip()
    chunks = []
    start = 0
    step = chunk_size - overlap

    while start < len(text):
        chunks.append(text[start:start + chunk_size])
        if start + chunk_size >= len(text):
            break
        start += step

    return chunks
