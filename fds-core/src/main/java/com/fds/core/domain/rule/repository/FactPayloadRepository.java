package com.fds.core.domain.rule.repository;

import com.fds.core.domain.rule.entity.FactPayload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FactPayloadRepository extends JpaRepository<FactPayload, String> {
    // 기본 기능만 있으면 되므로 추가 메소드 없음
}