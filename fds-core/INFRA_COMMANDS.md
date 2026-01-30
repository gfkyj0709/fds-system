# 🐳 FDS 인프라(Docker) 관리 명령어 모음

이 파일은 FDS 프로젝트의 DB, Kafka, Redis 컨테이너를 관리하기 위한 명령어 치트시트입니다.
터미널에서 `fds-core` 프로젝트 루트 경로(`docker-compose.yml`이 있는 곳)에서 실행하세요.

---

## 1. 실행 및 종료 (Lifecycle)

```bash
# 인프라 실행 (백그라운드)
docker-compose up -d

# 인프라 종료 (컨테이너 정지 및 삭제)
docker-compose down

# 인프라 재시작
docker-compose restart

# 컨테이너 상태 확인 (Up/Exit 여부)
docker-compose ps

# 전체 로그 확인 (실시간 -f)
docker-compose logs -f

# DB 로그만 확인
docker-compose logs -f postgres

# Kafka 로그만 확인
docker-compose logs -f kafka

# PostgreSQL 접속 (Password: fds_password)
docker exec -it fds-db psql -U fds_user -d fds_db

# Redis CLI 접속
docker exec -it fds-redis redis-cli

# 토픽 목록 확인
docker exec -it fds-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# 토픽 수동 생성 (fds.transactions)
docker exec -it fds-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic fds.transactions --partitions 1 --replication-factor 1