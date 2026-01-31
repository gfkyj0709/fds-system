package com.fds.core.domain.rule.repository;

import com.fds.core.domain.rule.entity.RuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RuleRepository extends JpaRepository<RuleEntity, String> {
    // 활성화된 룰만 조회
    // List<RuleEntity> findAllByIsActiveTrue();

    List<RuleEntity> findByIsActiveTrueOrderByPriorityAsc();
}