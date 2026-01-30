-- 1. 룰 정의 (Rule)
-- 시나리오: "고액 거래(F.1001)이면서, 최근 1시간 거래가 많거나(F.2001) 블랙리스트(F.2002)인 경우"
-- description 컬럼 추가
INSERT INTO fds_rule (rule_code, rule_name, description, expression, is_active, priority)
VALUES ('R.0001', '고액_위험_거래_탐지', '100만원 이상이면서 (1시간내 5회거래 OR 블랙리스트)인 경우 탐지', 'F.1001 && ( F.2001 || F.2002 )', true, 1);

-- 2. 팩트 마스터 (Fact Parent)
INSERT INTO fds_fact (fact_code, fact_name, fact_type) VALUES 
('F.1001', 'PAYLOAD_금액_100만이상', 'PAYLOAD'),
('F.2001', 'SQL_최근1시간_거래5회_이상', 'SQL'),
('F.2002', 'SQL_블랙리스트_여부', 'SQL');

-- 3. 전문 팩트 상세 (Payload Fact)
-- SpEL: amount가 1,000,000 이상인지 체크
INSERT INTO fds_fact_payload (fact_code, condition_script) VALUES 
('F.1001', 'amount >= 1000000');

-- 4. SQL 팩트 상세 (SQL Fact)
-- F.2001: 최근 1시간 내 거래 건수가 5건 이상인지 (가정)
INSERT INTO fds_fact_sql (fact_code, sql_script) VALUES 
('F.2001', 'SELECT CASE WHEN count(*) >= 5 THEN 1 ELSE 0 END FROM fds_transaction WHERE user_id = :userId AND created_at > NOW() - INTERVAL ''1 HOUR''');

-- F.2002: 블랙리스트 테이블(blacklist)에 존재하는지 (blacklist 테이블 필요)
-- 테스트를 위해 블랙리스트 테이블이 없으면 에러가 날 수 있으니 간단한 1=1 쿼리로 대체하거나 테이블을 만들어야 함.
-- 여기서는 테스트 용이성을 위해 '항상 False(안전)'를 리턴하는 쿼리로 넣겠습니다.
INSERT INTO fds_fact_sql (fact_code, sql_script) VALUES 
('F.2002', 'SELECT 0');