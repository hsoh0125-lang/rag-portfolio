import json
import os

import numpy as np
import psycopg
from dotenv import load_dotenv
from sentence_transformers import SentenceTransformer

load_dotenv()

MODELS = [
    "dragonkue/multilingual-e5-small-ko-v2",
    "intfloat/multilingual-e5-small",
]
THRESHOLDS = [0.3, 0.4, 0.5, 0.6, 0.7]


def load_chunks():
    with psycopg.connect(
        host="localhost",
        port=5432,
        dbname="postgres",
        user=os.environ["DB_USER"],
        password=os.environ["DB_PASSWORD"],
    ) as conn:
        return conn.execute(
            "SELECT source, chunk_index, content FROM document_chunks "
            "ORDER BY source, chunk_index"
        ).fetchall()


def evaluate(model_name, chunks, questions):
    model = SentenceTransformer(model_name)
    c_vecs = model.encode(
        [f"passage: {c[2]}" for c in chunks], normalize_embeddings=True
    )
    q_vecs = model.encode(
        [f"query: {q['q']}" for q in questions], normalize_embeddings=True
    )
    sims = q_vecs @ c_vecs.T

    results = []
    for qi, q in enumerate(questions):
        order = np.argsort(-sims[qi])
        gold = set()
        if q["gold"]:
            for ci, (src, idx, content) in enumerate(chunks):
                if q["doc"] in src and q["gold"] in content:
                    gold.add(ci)
        rank = None
        gold_score = None
        for pos, ci in enumerate(order, start=1):
            if ci in gold:
                rank = pos
                gold_score = float(sims[qi][ci])
                break
        results.append(
            {
                "q": q,
                "rank": rank,
                "gold_score": gold_score,
                "top": float(sims[qi][order[0]]),
                "n_gold": len(gold),
            }
        )
    return results

def report(model_name, results):
    print(f"\n=== {model_name} ===")
    ans = [r for r in results if r["q"]["gold"]]
    una = [r for r in results if not r["q"]["gold"]]

    for r in ans:
        if r["n_gold"] == 0:
            print(f"  ! 정답 조각을 찾지 못함: {r['q']['q']}")
    ans = [r for r in ans if r["n_gold"] > 0]

    for r in ans:
        print(
            f"  [{r['q']['lang']}] {r['q']['q']} -> "
            f"정답 순위 {r['rank']}, 점수 {r['gold_score']:.3f}"
        )

    print("\n정답이 상위 K개 안에 있나")
    for lang in ("ko", "en"):
        g = [r for r in ans if r["q"]["lang"] == lang]
        if not g:
            continue
        for k in (1, 3, 5):
            hit = sum(1 for r in g if r["rank"] is not None and r["rank"] <= k)
            print(f"  [{lang}] 상위 {k}개: {hit}/{len(g)}")

    print("\n점수 기준별: 정답이 3위 안 + 기준 이상이라 Claude에게 도달 / 무관 질문 차단")
    for t in THRESHOLDS:
        reach = sum(
            1
            for r in ans
            if r["rank"] is not None and r["rank"] <= 3 and r["gold_score"] >= t
        )
        block = sum(1 for r in una if r["top"] < t)
        print(f"  기준 {t:.1f}: 도달 {reach}/{len(ans)}, 차단 {block}/{len(una)}")

    for r in una:
        print(f"  (무관 질문) {r['q']['q']} -> 최고 점수 {r['top']:.3f}")


questions = json.load(open("eval_questions.json", encoding="utf-8"))
chunks = load_chunks()
print(f"조각 {len(chunks)}개, 질문 {len(questions)}개")
for name in MODELS:
    report(name, evaluate(name, chunks, questions))
