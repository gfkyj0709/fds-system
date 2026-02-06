-- ==========================================
-- 0. 기존 데이터 초기화 (FK 제약조건 고려하여 자식 -> 부모 순서로 삭제)
-- ==========================================
-- (ddl-auto: create-drop 사용 시엔 불필요하지만, update 사용 시 중복 방지용)
DELETE FROM fds_rule;
DELETE FROM fds_rule_group;
DELETE FROM fds_system;
DELETE FROM fds_fact_payload;
DELETE FROM fds_fact;
DELETE FROM fds_action_code;


-- ==========================================
-- 1. 기초 데이터 정의 (대응 코드 & 시스템)
-- ==========================================

-- 1-1. 대응 코드 (Action Code) : 00~99
INSERT INTO fds_action_code (code, action_type, description) VALUES ('00', 'ALLOW', '정상 승인');
INSERT INTO fds_action_code (code, action_type, description) VALUES ('10', 'BLOCK_CARD', '카드 결제 제한 (타 수단 유도)');
INSERT INTO fds_action_code (code, action_type, description) VALUES ('20', 'REQUIRE_OTP', '추가 인증(OTP) 요구');
INSERT INTO fds_action_code (code, action_type, description) VALUES ('99', 'BLOCK_ALL', '모든 결제 차단');

-- 1-2. 시스템 정의
INSERT INTO fds_system (system_id, system_name) VALUES ('SYS_PAY', '쇼핑몰 결제 시스템');


-- ==========================================
-- 2. 룰 그룹 정의 (시스템에 소속됨)
-- ==========================================

-- 그룹 1: 금액 정책 그룹 -> SYS_PAY 소속
INSERT INTO fds_rule_group (group_id, system_id, group_name) 
VALUES ('GRP_AMT', 'SYS_PAY', '고액/이상금액 탐지 그룹');

-- 그룹 2: 속도 정책 그룹 -> SYS_PAY 소속
INSERT INTO fds_rule_group (group_id, system_id, group_name) 
VALUES ('GRP_VELO', 'SYS_PAY', '반복/속도위반 탐지 그룹');


-- ==========================================
-- 3. 팩트(Fact) 정의
-- ==========================================

-- 팩트 1: 고액 체크 (Payload 타입)
INSERT INTO fds_fact (fact_id, fact_name, description, dtype, is_active) 
VALUES ('#F.0001', '고액금액체크', '거래 금액 100만 이상 여부', 'PAYLOAD', true);

INSERT INTO fds_fact_payload (fact_id, condition_script) 
VALUES ('#F.0001', 'amount');

-- 팩트 2: 최근 거래 횟수 (Redis 타입)
INSERT INTO fds_fact (fact_id, fact_name, description, dtype, is_active) 
VALUES ('#F.0002', '최근거래횟수', '최근 1분간 거래 빈도', 'REDIS', true);


-- ==========================================
-- 4. 룰(Rule) 정의 (최종 조립)
-- ==========================================

-- 룰 1: 고액 결제 제어
-- 조건: 팩트(#F.0001) >= 1000000
-- 소속: GRP_AMT
-- 조치: 10 (카드 차단)
INSERT INTO fds_rule (rule_id, rule_name, description, expression, is_active, priority, group_id, action_code)
VALUES ('#R.0001', '고액결제제어', '100만원 이상 시 카드 차단', '고액금액체크 >= 1000000', true, 1, 'GRP_AMT', '10');

-- 룰 2: 속도 위반 차단
-- 조건: 팩트(#F.0002) >= 5
-- 소속: GRP_VELO
-- 조치: 99 (전면 차단)
INSERT INTO fds_rule (rule_id, rule_name, description, expression, is_active, priority, group_id, action_code)
VALUES ('#R.0002', '속도위반차단', '1분내 5회 이상 시 즉시 차단', '최근거래횟수 >= 5', true, 2, 'GRP_VELO', '99');