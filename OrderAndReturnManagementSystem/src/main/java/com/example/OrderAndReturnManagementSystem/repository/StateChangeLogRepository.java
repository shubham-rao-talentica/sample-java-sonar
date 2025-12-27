package com.example.OrderAndReturnManagementSystem.repository;

import com.example.OrderAndReturnManagementSystem.model.StateChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StateChangeLogRepository extends JpaRepository<StateChangeLog, Long> {
    List<StateChangeLog> findByEntityTypeAndEntityIdOrderByTimestampDesc(String entityType, Long entityId);
}

