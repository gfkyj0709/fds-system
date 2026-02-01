-- 0. 기존 데이터 초기화 (충돌 방지)
DELETE FROM fds_rule;
DELETE FROM fds_fact_payload;
DELETE FROM fds_fact_sql;
DELETE FROM fds_fact;

-- 1. 팩트 정의 (ID: #F.xxxx)
INSERT INTO fds_fact (fact_id, fact_name, description, dtype, is_active) 
VALUES ('#F.0001', '고액금액체크', '거래 금액 체크', 'PAYLOAD', true);

INSERT INTO fds_fact_payload (fact_id, condition_script)
VALUES ('#F.0001', 'amount');

-- -- Redis 팩트 추가
-- INSERT INTO fds_fact (fact_id, fact_name, description, dtype, is_active) 
-- VALUES ('#F.0002', '최근거래횟수', '1분간 거래 빈도', 'REDIS', true);

-- INSERT INTO fds_fact_payload (fact_id, condition_script)
-- VALUES ('#F.0002', 'amount');


-- 2. 룰 정의 (ID: #R.xxxx)
-- ⭐ 중요: DB에는 '중위 표기법'으로 넣습니다! (띄어쓰기 필수)

-- 룰 1: 고액금액체크가 1000000 보다 크거나 같으면(>=)
INSERT INTO fds_rule (rule_id, rule_name, description, expression, is_active, priority)
VALUES ('#R.0001', '고액결제차단룰', '100만원 이상 차단', 'F.0001 >= 1000000', true, 1);

-- -- 룰 2: 최근거래횟수가 5 보다 크거나 같으면(>=)
-- INSERT INTO fds_rule (rule_id, rule_name, description, expression, is_active, priority)
-- VALUES ('#R.0002', '속도위반차단룰', '5회 이상 거래 차단', '#F.0002 >= 5', true, 2);