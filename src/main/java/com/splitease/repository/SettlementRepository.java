package com.splitease.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.splitease.model.Settlement;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {
    
}
