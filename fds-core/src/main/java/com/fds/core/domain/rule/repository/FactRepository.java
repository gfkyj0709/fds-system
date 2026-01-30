package com.fds.core.domain.rule.repository;

import com.fds.core.domain.rule.entity.Fact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FactRepository extends JpaRepository<Fact, String> {
}