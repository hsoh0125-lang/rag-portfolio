# RAG Portfolio - 문서 질의응답 서비스

PDF나 텍스트 문서를 올리면, 질문과 관련된 부분을 먼저 찾아서 그 내용을 근거로 답하고 출처를 함께 보여 주는 서비스입니다. (RAG: Retrieval-Augmented Generation)

## 실행 화면

**질문과 답변, 출처**

![질문과 답변](docs/images/qa-answer.png)

**PDF 올리기와 문서 목록**

![문서 올리기와 목록](docs/images/upload-list.png)

## 주요 기능

- **문서 올리기**: PDF를 올리면 글자를 뽑아 200자 단위로 나누고, 의미를 숫자(벡터)로 바꿔 DB에 저장합니다.
- **질문과 답변**: 질문과 가까운 조각 3개를 찾아 Claude에게 근거로 주고 답을 받습니다. 근거가 약하면 "문서에서 찾을 수 없습니다"라고 답합니다.
- **출처 표시**: 답변 아래에 문서 이름, 조각 번호, 유사도 점수를 함께 보여 줍니다.
- **올린 문서 목록**: 올린 문서와 조각 수를 보여 주고, 업로드 직후 자동으로 갱신합니다.

## 구조

```
React 화면 → Spring Boot (API 서버) → FastAPI (AI 서비스) → pgvector DB
                                                         → Claude API
```

| 부분 | 폴더 | 하는 일 |
|---|---|---|
| 화면 | `frontend/` | 질문, PDF 올리기, 문서 목록 (React, Vite) |
| API 서버 | `backend/` | 요청 검사, AI 서비스 호출, 에러 응답 정리 (Spring Boot, Java 21) |
| AI 서비스 | `ai-service/` | 조각 내기, 임베딩, 벡터 검색, 답변 요청 (FastAPI) |
| DB | `docker-compose.yml` | 문서 조각과 벡터 저장 (PostgreSQL + pgvector) |

Spring Boot, FastAPI, DB는 Docker Compose로 한 번에 실행합니다. 화면은 개발 서버(Vite)로 따로 실행합니다.

## 기술 스택

- **Backend**: Java 21, Spring Boot 4, Maven
- **AI 서비스**: Python, FastAPI, 임베딩 모델 `dragonkue/multilingual-e5-small-ko-v2`(384차원), Claude API
- **DB**: PostgreSQL + pgvector (코사인 유사도 검색)
- **Frontend**: React, Vite, react-markdown
- **실행 환경**: Docker Compose

## 실행 방법

### 준비물

- Docker Desktop
- Java 21
- Node.js (LTS)
- Anthropic API 키

### 1. 환경 변수 파일 만들기

예시 파일을 복사해서 값을 채웁니다.

```bash
cp .env.example .env
cp ai-service/.env.example ai-service/.env
```

- `.env` 파일에는 DB 비밀번호와 API 키가 들어갑니다. 이 파일들은 `.gitignore`에 들어 있으며, **절대 GitHub에 올리지 마세요.**

### 2. 백엔드 빌드

```bash
cd backend
./mvnw -q package -DskipTests
cd ..
```

### 3. 서버 실행

```bash
docker compose up -d --build
```

처음에는 임베딩 모델과 PyTorch를 내려받느라 몇 분 걸립니다. 한 번 받은 모델은 Docker 볼륨에 저장되어 다음부터는 빨라집니다.

### 4. 화면 실행

```bash
cd frontend
npm install
npm run dev
```

브라우저에서 `http://localhost:5173`을 엽니다.

### 종료

```bash
docker compose down
```

`docker compose down -v`는 쓰지 마세요. 저장된 문서 데이터와 모델 캐시가 지워집니다.

## API

화면은 Spring Boot(`http://localhost:8080`)만 호출합니다.

| 메서드 | 주소 | 설명 |
|---|---|---|
| POST | `/api/ask` | 질문을 보내고 답변과 출처를 받습니다. |
| POST | `/api/ingest/pdf` | PDF를 올립니다. (`file` 필드, 최대 10MB) |
| GET | `/api/sources` | 올린 문서와 조각 수 목록을 받습니다. |

```bash
curl -X POST http://localhost:8080/api/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "도커가 뭐야?"}'
```

### 에러 응답

| 상태 | 언제 |
|---|---|
| 400 | 질문이 비었거나 500자를 넘을 때, 파일이 없거나 비었을 때 |
| 413 | PDF가 10MB를 넘을 때 |
| 502 | AI 서비스에 연결하지 못했을 때 |

## 테스트

```bash
cd backend
./mvnw test
```

컨트롤러 테스트 18개가 있습니다. AI 서비스는 가짜로 바꿔서 검사하므로, 실제로 서버를 켜서 확인하는 것도 함께 합니다.

## 알려진 한계와 개선 계획

- **영어 표 PDF 검색이 약합니다.** 표 제목과 숫자가 서로 다른 조각으로 나뉘어, "총 중량" 같은 질문에서 답을 못 찾는 경우가 있습니다.
- 조각이 단어나 표 중간에서 잘릴 수 있습니다.
- 검색 결과가 3개뿐이라, 비슷한 문서가 여러 개면 정답 조각이 밀릴 수 있습니다.
- 개선 계획: PDF 글자 정리와 조각 나누기 개선, 키워드와 의미를 섞은 검색, 평가 질문 확대(`ai-service/eval_questions.json`, `ai-service/eval_search.py`), `TOP_K`와 `MIN_SCORE` 조절

## 주의사항

- 올린 문서는 DB에 저장되고, 질문할 때 관련 부분이 Claude API로 전달됩니다. **개인정보나 기밀 문서는 올리지 마세요.**
- 현재 API에는 로그인(인증)이 없습니다. 그래서 포트를 내 컴퓨터(`127.0.0.1`)에서만 열어 두었습니다. 인터넷에 공개하려면 인증을 먼저 붙여야 합니다.

## 개발 기록

[docs/devlog.md](docs/devlog.md)에 개발 과정을 적고 있습니다.
