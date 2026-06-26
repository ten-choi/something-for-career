# PRD: 이벤트 중계 플랫폼

> 여러 서비스에서 발생하는 이벤트를 안전하게 수신하여, 외부 시스템으로 신뢰성 있게 전달하는 플랫폼

---

## 1. 기술 스택

| 영역 | 기술 |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.x |
| Message Broker | Apache Kafka |
| Cache / Rate Limit | Redis |
| Database | PostgreSQL |
| Build | Gradle |
| 인프라 | Docker Compose |

> **Kafka, Redis, PostgreSQL은 Docker Compose로 로컬 환경을 구성한다.**
> 애플리케이션 코드만 로컬에서 직접 실행하고, 나머지 인프라는 컨테이너로 띄운다.

---

## 2. 핵심 개념

### 멀티 테넌시
- 테넌트마다 고유한 **API Key** 발급
- 단일 DB에 `tenant_id` 컬럼으로 데이터 격리
- Redis 토큰 버킷으로 테넌트별 **요청 수 제한**

### 이벤트 흐름
```
클라이언트 → POST /events
           → Kafka (tenantId 기준 파티셔닝)
           → Consumer → 외부 Webhook 호출
           → 성공: DELIVERED / 실패: 지수 백오프 재시도 → DLQ
```

### 신뢰성 보장
- **재시도**: 지수 백오프 (1s → 2s → 4s → 8s, 최대 5회)
- **DLQ**: 재시도 소진 시 Dead Letter Queue로 이동
- **멱등성**: `idempotency_key` 중복 수신 차단
- **서킷 브레이커**: Resilience4j로 외부 시스템 장애 전파 방지

---

## 3. API

### 테넌트
| Method | Path | 설명 |
|---|---|---|
| POST | `/api/v1/tenants` | 테넌트 생성 + API Key 발급 |
| GET | `/api/v1/tenants/{tenantId}` | 테넌트 조회 |

### 이벤트
| Method | Path | 설명 |
|---|---|---|
| POST | `/api/v1/events` | 이벤트 수신 (API Key 필수) |
| GET | `/api/v1/events/{eventId}` | 이벤트 상태 조회 |
| GET | `/api/v1/events?tenantId=&status=&page=` | 이벤트 목록 |

### DLQ
| Method | Path | 설명 |
|---|---|---|
| GET | `/api/v1/dlq?tenantId=` | DLQ 이벤트 목록 |
| POST | `/api/v1/dlq/{eventId}/replay` | DLQ 이벤트 재처리 |

---

## 4. 데이터 모델

```sql
-- 테넌트
tenants: id(UUID), name, api_key(UNIQUE), webhook_url, rate_limit(INT), created_at

-- 이벤트
events: id(UUID), tenant_id(FK), payload(JSONB),
        status(PENDING|PROCESSING|DELIVERED|FAILED|DLQ),
        attempt_count, idempotency_key(UNIQUE), created_at, updated_at

-- 시도 이력
event_attempts: id(UUID), event_id(FK), attempt_no,
                status(SUCCESS|FAILURE), response_code, error_message, attempted_at
```

---

## 5. 패키지 구조

```
com/example/demo/
├── tenant/          Tenant, TenantRepository, TenantService, TenantController
├── event/           Event, EventStatus, EventRepository, EventService, EventController, EventProducer
├── worker/          EventConsumer, WebhookDispatcher, RetryHandler
├── dlq/             DlqConsumer, DlqService, DlqController
├── ratelimit/       RateLimitFilter
├── common/          ApiKeyAuthFilter, IdempotencyService
│   └── exception/   GlobalExceptionHandler, BusinessException
└── DemoApplication
```

---

## 6. 구현 순서

1. **환경 구성** — `docker-compose.yml` 작성 (Kafka, Zookeeper, Redis, PostgreSQL) + Gradle 의존성 추가 (Resilience4j)
2. 테넌트 CRUD + API Key 발급
3. 이벤트 수신 API → Kafka 발행
4. Kafka Consumer → 외부 Webhook 호출 → 상태 업데이트
5. 재시도 로직 (지수 백오프)
6. DLQ 처리 (재시도 소진 시 이동)
7. Redis 토큰 버킷 Rate Limiting
8. 멱등성 검사 (`idempotency_key` 중복 차단)
9. DLQ 재처리 API
10. 모니터링 (Spring Actuator + Micrometer)



| 서비스 이름        | 주요 기능         | 멀티테넌트 | 재시도/DLQ | 운영성    |
| ------------- | ------------- | ----- | ------- | ------ |
| Hookdeck      | Webhook 안정 처리 | ✔️    | ✔️      | ✔️     |
| Pipedream     | 이벤트 → 작업 체인   | ✔️    | 제한      | 일부     |
| n8n           | 자동화/변환        | ✔️    | 사용자 설정  | 일부     |
| EventBridge   | Rule 기반 이벤트   | ✔️    | ✔️      | 클라우드   |
| Temporal      | 워크플로우/상태      | ✔️    | ✔️      | ✔️     |
| Kafka         | 이벤트 버스        | ✔️    | 구현 필요   | 사용자 책임 |
| Webhook Relay | 웹훅 리시빙/리플레이   | 일부    | 제한      | 간단     |
