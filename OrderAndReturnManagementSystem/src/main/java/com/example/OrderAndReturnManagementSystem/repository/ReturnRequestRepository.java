package com.example.OrderAndReturnManagementSystem.repository;

import com.example.OrderAndReturnManagementSystem.model.ReturnRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {
    Optional<ReturnRequest> findByReturnNumber(String returnNumber);
}

