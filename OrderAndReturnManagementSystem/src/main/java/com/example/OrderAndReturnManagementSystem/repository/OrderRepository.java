package com.example.OrderAndReturnManagementSystem.repository;

import com.example.OrderAndReturnManagementSystem.model.Order;
import com.example.OrderAndReturnManagementSystem.model.OrderState;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);
    List<Order> findAllByState(OrderState state);
}

