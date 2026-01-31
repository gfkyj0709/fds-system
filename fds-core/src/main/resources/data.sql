-- 1. 기존 데이터 초기화 (충돌 방지)
DELETE FROM fds_rule;
DELETE FROM fds_fact_payload;
DELETE FROM fds_fact_sql;
DELETE FROM fds_fact;

-- 2. 팩트(Fact) 정의
-- ID 변경: #F.0001 (점(.)과 샵(#) 포함)
INSERT INTO fds_fact (fact_id, fact_name, description, dtype) 
VALUES ('#F.0001', '고액금액체크', '거래 금액이 100만원 이상인지 확인', 'PAYLOAD');

-- 3. 팩트 상세(Payload) 정의
-- ID 매핑: #F.0001
INSERT INTO fds_fact_payload (fact_id, condition_script)
VALUES ('#F.0001', 'amount >= 1000000');

-- 4. 룰(Rule) 정의
-- ID 변경: #R.0001
-- expression 변경: F1001 -> #F.0001 (위에서 정의한 팩트 ID와 일치해야 함)
INSERT INTO fds_rule (rule_id, rule_name, description, expression, is_active, priority)
VALUES ('#R.0001', '고액결제차단룰', '100만원 이상 결제 시 즉시 차단', '#F.0001', true, 1);