package com.example.OrderAndReturnManagementSystem.service;

import java.math.BigDecimal;
import java.util.Map;

public interface PaymentGatewayClient {
    Map<String, Object> refund(String returnNumber, BigDecimal amount);
}

