# fds-system

**Java 21 · Spring Boot 3.5 기반 FDS(Fraud Detection System) 룰 엔진**

결제 요청이 들어오면 DB에 정의된 룰을 메모리에서 평가해 **승인 / 차단**을 즉시 판정하고,
통과한 거래는 Kafka로 넘겨 비동기로 적재하는 구조를 직접 구현한 프로젝트입니다.

- 룰을 코드가 아니라 **데이터(DB)** 로 정의하고, 서버 기동 시 또는 API 호출로 다시 읽어 반영
- 사람이 읽는 수식(`고액금액체크 >= 1000000`)을 **후위 표기식으로 변환**해 스택으로 계산
- 팩트(Fact) 종류별 실행기를 **전략 패턴으로 라우팅** (Payload/SpEL, Redis 카운터, SQL)
- 판정은 동기·경량으로, 적재는 Kafka로 분리

> 학습·포트폴리오 목적의 구현입니다. 로컬 데모용 계정/비밀번호만 사용하며 실제 고객·거래 데이터는 포함하지 않습니다.

---

## 아키텍처

```
                      ┌──────────────────────────────────────────────┐
  POST /auth ───────▶ │ TransactionController                        │
                      └──────────────┬───────────────────────────────┘
                                     ▼
                      ┌──────────────────────────────────────────────┐
                      │ FdsService                                   │
                      │  1) Redis 최근 1분 거래 횟수 +1              │
                      │  2) 활성 룰을 priority 순으로 평가           │
                      │  3) 하나라도 걸리면 즉시 BLOCK               │
                      └──────┬───────────────────────┬───────────────┘
                             ▼                       ▼
             ┌────────────────────────┐   ┌──────────────────────────┐
             │ RuleManager (캐시)     │   │ Kafka Producer           │
             │  룰·팩트 로딩/파싱     │   │  fds.transaction.request │
             └───────────┬────────────┘   └────────────┬─────────────┘
                         ▼                             ▼
             ┌────────────────────────┐   ┌──────────────────────────┐
             │ RuleEngineService      │   │ Kafka Consumer           │
             │  후위식 스택 계산      │   │  → Postgres 저장         │
             └───────────┬────────────┘   └──────────────────────────┘
                         ▼
             ┌────────────────────────────────────────────┐
             │ FactExecutorRouter (전략 패턴)             │
             │  ├ PayloadFactExecutor : SpEL 실행         │
             │  ├ RedisFactExecutor   : 거래 횟수 조회    │
             │  └ SqlFactExecutor     : SQL 조회          │
             └────────────────────────────────────────────┘
```

### 판정 흐름

1. **요청 수신** — `POST /api/v1/transaction/auth`로 `userId`, `amount`, `merchantName`, `country`를 받습니다.
2. **속도 집계** — Redis 키 `user:{userId}:count`를 `INCR`하고 최초 생성 시 TTL 60초를 겁니다.
3. **룰 평가** — `RuleManager`가 보관한 활성 룰을 `priority` 오름차순으로 돌며 평가합니다.
4. **팩트 계산** — 룰 수식의 피연산자(`#F.0001` 등)는 `FactExecutorRouter`가 타입에 맞는 실행기로 보냅니다.
5. **후위식 계산** — `RuleEngineService`가 스택으로 `>=`, `&&`, `||` 등을 계산합니다. 비교는 `BigDecimal`로 처리합니다.
6. **판정** — 룰 하나라도 `true`면 즉시 `BLOCK`(DENY)으로 종료하고, 아니면 `PASS` 후 Kafka로 적재를 넘깁니다.
7. **적재** — `TransactionConsumer`가 `fds.transaction.request`를 구독해 `transaction_history`에 저장합니다.

---

## 룰 모델 (System – Group – Rule)

룰은 `시스템 → 룰 그룹 → 룰` 3계층으로 나뉘고, 각 룰은 **팩트(조건 재료)** 와 **조치 코드**를 참조합니다.

| 테이블 | 역할 | 예 |
| --- | --- | --- |
| `fds_system` | 업무 시스템 | `SYS_PAY` 쇼핑몰 결제 |
| `fds_rule_group` | 시스템 안의 정책 그룹 | `GRP_AMT` 고액/이상금액, `GRP_VELO` 반복/속도 |
| `fds_fact` (+ `fds_fact_payload`, `fds_fact_sql`) | 조건 재료 | `#F.0001` 고액금액체크, `#F.0002` 최근거래횟수 |
| `fds_rule` | 최종 룰 | `#R.0001` `고액금액체크 >= 1000000` → `10` |
| `fds_action_code` | 조치 코드 | `00` 승인, `10` 카드 제한, `20` OTP 요구, `99` 전면 차단 |

`data.sql`에 아래 2개 룰이 시드 데이터로 들어 있습니다.

```sql
-- 100만원 이상이면 카드 결제 제한
INSERT INTO fds_rule (rule_id, rule_name, expression, is_active, priority, group_id, action_code)
VALUES ('#R.0001', '고액결제제어', '고액금액체크 >= 1000000', true, 1, 'GRP_AMT', '10');

-- 1분 내 5회 이상이면 전면 차단
INSERT INTO fds_rule (rule_id, rule_name, expression, is_active, priority, group_id, action_code)
VALUES ('#R.0002', '속도위반차단', '최근거래횟수 >= 5', true, 2, 'GRP_VELO', '99');
```

### 수식은 어떻게 계산되나

`RuleManager`가 기동 시 룰을 읽으면서 세 단계를 거칩니다.

```
"고액금액체크 >= 1000000"                 // DB에 저장된 원본 수식 (사람이 읽는 형태)
      │  팩트 이름 → 팩트 ID 치환
      ▼
"#F.0001 >= 1000000"
      │  PostfixConverter (중위 → 후위)
      ▼
["#F.0001", "1000000", ">="]              // RuleEntity.postfixExpression (메모리)
```

평가할 때는 이 후위식을 스택에 넣고, 피연산자를 만나면 팩트 실행기로 값을 구해 push,
연산자를 만나면 두 값을 pop해 계산합니다. 팩트가 아닌 토큰은 숫자 상수로 취급합니다.

### 팩트 실행기 (전략 패턴)

| 실행기 | 대상 | 동작 |
| --- | --- | --- |
| `PayloadFactExecutor` | `dtype = PAYLOAD` | `condition_script`를 **SpEL**로 실행 (`amount`, `country` 등 거래 필드 참조) |
| `RedisFactExecutor` | `type = REDIS` | Redis에서 최근 1분 거래 횟수 조회 |
| `SqlFactExecutor` | `dtype = SQL` | `sql_script`를 `NamedParameterJdbcTemplate`으로 실행 |

`FactExecutorRouter`가 `@Primary`로 등록되어 있어 `RuleEngineService`는 실행기 하나만 주입받고도
팩트 종류에 따라 알맞은 구현으로 위임됩니다. 새 팩트 타입은 실행기를 추가하고 라우터에 분기만 더하면 됩니다.

---

## API

| Method | Path | 설명 |
| --- | --- | --- |
| `POST` | `/api/v1/transaction/auth` | 거래 판정 (ALLOWED / BLOCKED) |
| `POST` | `/api/v1/transaction/rules/reload` | DB에서 룰·팩트를 다시 읽어 캐시 갱신 |
| `GET` | `/swagger-ui/index.html` | Swagger UI (springdoc-openapi) |

### 거래 판정

```bash
curl -X POST http://localhost:8080/api/v1/transaction/auth \
  -H 'Content-Type: application/json' \
  -d '{"userId":"user-1","amount":1500000,"merchantName":"DemoShop","country":"KR"}'
```

- 금액이 100만원 이상이면 `#R.0001`에 걸려 `BLOCKED`
- 같은 사용자가 1분 안에 5번째 요청을 보내면 `#R.0002`에 걸려 `BLOCKED`
- 그 외에는 `ALLOWED` (이때만 Kafka로 적재)

### 룰 리로드

```bash
curl -X POST http://localhost:8080/api/v1/transaction/rules/reload
# Rules Reloaded! Active Rules: 2
```

DB에서 룰을 수정한 뒤 이 API를 호출하면 재기동 없이 반영됩니다.
서버 기동 시에는 `ApplicationReadyEvent`에서 자동으로 한 번 로딩합니다.

---

## 로컬 실행

### 준비물
- JDK 21
- Docker / Docker Compose

### 1. 인프라 기동 (Postgres 16 + Redis 7 + Kafka KRaft)

```bash
cd fds-core
docker compose up -d
docker compose ps        # fds-db, fds-redis, fds-kafka 확인
```

### 2. 애플리케이션 실행

```bash
cd fds-core
./gradlew bootRun
```

기동하면 `data.sql`이 시드 데이터를 넣고, `RuleManager`가 룰을 파싱해 로그에 활성 룰 목록을 출력합니다.

```
🔄 [RuleManager] 룰 & 팩트 데이터 로딩 시작
🔹 [#R.0001] 고액결제제어
   ㄴ 수식: 고액금액체크 >= 1000000  ->  (변환) #F.0001 1000000 >=
✅ 로딩 완료 (소요시간: 12ms). 총 활성 룰: 2개
```

### 3. 테스트

```bash
# 단위 테스트 (Mockito, 인프라 불필요)
./gradlew test --tests 'com.fds.core.domain.rule.service.RuleEngineServiceTest'

# 전체 테스트 (로컬 Postgres·Kafka 필요 → 먼저 docker compose up -d)
./gradlew test
```

`TransactionConsumerTest`는 `@SpringBootTest`로 실제 Kafka 토픽(`fds.transaction.request`)에 메시지를 보내
거래가 DB에 저장되는지 확인합니다.

---

## 프로젝트 구조

```
fds-core
├── src/main/java/com/fds/core
│   ├── controller                # 거래 판정·룰 리로드 API
│   ├── config/RedisConfig        # RedisTemplate 직렬화 설정
│   └── domain
│       ├── rule
│       │   ├── entity            # FdsSystem / RuleGroup / Fact / RuleEntity / ActionCode
│       │   ├── repository        # JPA 리포지토리
│       │   ├── service           # RuleManager(로딩·파싱), RuleEngineService(평가), RedisService
│       │   ├── service/executor  # 팩트 실행기 + FactExecutorRouter
│       │   ├── util              # PostfixConverter (중위 → 후위)
│       │   └── infrastructure    # FactExecutor 인터페이스
│       └── transaction
│           ├── entity            # TransactionEntity
│           ├── infrastructure/kafka  # Producer / Consumer
│           └── service           # FdsService (판정 오케스트레이션)
└── src/main/resources
    ├── application.yaml          # 로컬 데모용 접속 정보
    └── data.sql                  # 액션코드·시스템·그룹·팩트·룰 시드
```

### 설정

`application.yaml`의 접속 정보는 `docker-compose.yml`과 동일한 로컬 데모 값입니다.

| 항목 | 값 |
| --- | --- |
| Postgres | `localhost:5432/fds_db` (`fds_user` / `fds_password`) |
| Redis | `localhost:6379` |
| Kafka | `localhost:9092`, 토픽 `fds.transaction.request` |

> 계정·비밀번호는 데모용입니다. 실제 환경에 배포할 때는 환경변수·시크릿으로 대체해야 합니다.

---

## 구현 범위와 한계

- 룰 캐시는 **단일 인스턴스 메모리**에 있습니다. 여러 대로 늘리면 리로드 API를 모든 인스턴스에 전파하는 절차가 필요합니다.
- 룰 평가는 **priority 순 첫 매칭에서 즉시 차단**하는 구조입니다. 조치 코드(`REQUIRE_OTP`, `BLOCK_CARD` 등)는 데이터로 정의되어 있지만, 현재 판정 결과는 승인/차단 두 가지로만 나갑니다.
- 룰 로딩은 전체 재적재 방식이며, 파싱에 실패한 룰은 로그를 남기고 제외됩니다.
- SpEL로 `condition_script`를 실행하므로, 팩트 스크립트는 신뢰할 수 있는 관리자만 등록해야 합니다.
