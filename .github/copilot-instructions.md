# Copilot / AI Agent 사용 지침 (간략)

이 문서는 이 레포지토리에서 AI 코딩 에이전트가 신속히 생산적으로 작업하기 위한 핵심 정보만 요약합니다.

**프로젝트 개요**
- **앱 유형:** Spring Boot 애플리케이션 (단일 모듈 `fds-core`). 엔트리포인트: [FdsCoreApplication](fds-core/src/main/java/com/fds/core/FdsCoreApplication.java#L1).
- **주요 책임:** 거래(Transaction) 엔터티를 JPA로 보관하고, Kafka로 메시징하며, Redis를 캐시/세션으로 활용할 수 있음. 핵심 엔티티 예: [TransactionEntity](fds-core/src/main/java/com/fds/core/entity/TransactionEntity.java#L1).

**핵심 파일/설정**
- 빌드와 의존성: [fds-core/build.gradle](fds-core/build.gradle#L1) — Java 21 툴체인, `spring-boot`, `spring-kafka`, `spring-data-jpa` 포함.
- 애플리케이션 설정: [application.yaml](fds-core/src/main/resources/application.yaml#L1) — Postgres, Kafka 접속 정보와 직렬화 설정이 여기에 있음. (구체값은 로컬/도커 환경에 맞게 조정 필요)
- Docker/compose: [fds-core/docker-compose.yml](fds-core/docker-compose.yml#L1) — 로컬 통합 테스트용 서비스 스택 참고.
- 테스트: [FdsCoreApplicationTests](fds-core/src/test/java/com/fds/core/FdsCoreApplicationTests.java#L1), [KafkaIntegrationTest](fds-core/src/test/java/com/fds/core/KafkaIntegrationTest.java#L1)

**아키텍처 및 데이터 흐름(요약)**
- 트랜잭션 생성 → `TransactionEntity`에 저장(Postgres)
- 특정 이벤트/파이프라인은 Kafka로 발행/구독 (설정은 `application.yaml` 참조)
- Redis 사용은 `build.gradle` 의존성에서 확인되지만 구체 사용처는 코드 탐색이 필요함

**개발/빌드/테스트 워크플로(실제 명령)**
- 전체 빌드: `./fds-core/gradlew build` 또는 루트에서 `./gradlew`(프로젝트 루트에 gradle wrapper가 있으면 동일)
- 테스트: `./fds-core/gradlew test`
- 도커로 통합 환경 실행: `docker-compose -f fds-core/docker-compose.yml up` (개발자는 로컬 Postgres/Kafka가 없을 때 사용)
- JVM: 프로젝트는 Java 21 toolchain으로 설정되어 있음 — 로컬 JVM이 다른 경우 `gradle`이 toolchain을 사용하도록 보장

**프로젝트 특이 사항 / 규칙(발견된 것만 기록)**
- Lombok을 사용하니, IDE에서 annotation processing 활성화 필요(`@Builder`, `@Getter` 등).
- 엔티티의 기본값 처리는 `@PrePersist`에서 수행함 — 예: `TransactionEntity#prePersist()`는 `status` 기본값을 `PENDING`으로 설정합니다. 수정 시 이 동작을 고려하세요. ([TransactionEntity](fds-core/src/main/java/com/fds/core/entity/TransactionEntity.java#L1))
- `application.yaml`에 있는 Kafka deserializer/serializer 설정의 철자나 경로가 틀리면 런타임 `ClassNotFoundException`이 발생합니다. 설정을 변경할 때 정확한 FQCN을 사용하세요. ([application.yaml](fds-core/src/main/resources/application.yaml#L1))

**통합 포인트 및 외부 의존성**
- PostgreSQL: `jdbc:postgresql://localhost:5432/fds_db` (기본값, `application.yaml` 참조)
- Kafka: `localhost:9092` (기본값, 통합 테스트에서 사용)
- Redis: 의존성 존재 (`spring-boot-starter-data-redis`) — 실제 사용 위치는 코드 탐색 필요

**에이전트 행동 규칙 (구체적, 이 코드베이스 한정)**
- 변경 범위를 좁게 유지: 기존 public API나 DB 스키마를 변경해야 하면 PR 설명에 마이그레이션/데이터 영향 표기.
- 테스트 우선 확인: Kafka나 DB를 건드리는 변경은 기존 `KafkaIntegrationTest`와 관련 테스트를 로컬에서 실행해 검증.
- 설정값을 변경할 때는 `application.yaml`과 `fds-core/docker-compose.yml` 두 곳을 함께 점검.
- 새로운 엔티티 필드 추가 시 JPA `ddl-auto` 설정(`update`)을 고려하되, 운영 환경에서는 수동 마이그레이션을 권장.

**예시 요청 템플릿 (에이전트에게 요청할 때 사용)**
"`TransactionEntity`에 `merchantCategory` 필드를 추가하고, 저장 시 기본값을 'UNKNOWN'으로 설정하는 변경 PR을 만들어줘. 관련 단위/통합 테스트도 추가하고 `application.yaml` 변경은 없음." — 이렇게 하면 변경 범위와 테스트 요구가 명확해집니다.

피드백 요청: 이 파일에 누락된 핵심 정보(예: 도커 비밀, CI 트리거, 추가 설정 파일 등)가 있으면 알려주세요. 바로 반영하겠습니다.
