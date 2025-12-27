package com.example.OrderAndReturnManagementSystem.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Component
public class PaymentGatewayClientImpl implements PaymentGatewayClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentGatewayClientImpl.class);
    private final RestTemplate restTemplate = new RestTemplate();
    private final String refundUrl;

    public PaymentGatewayClientImpl(@Value("${app.payment.refund-url:http://localhost:8080/mock/payment/refund}") String refundUrl) {
        this.refundUrl = refundUrl;
    }

    @Override
    public Map<String, Object> refund(String returnNumber, BigDecimal amount) {
        Map<String, Object> req = new HashMap<>();
        req.put("returnNumber", returnNumber);
        req.put("amount", amount);
        log.info("Calling payment gateway refund at {} for return {} amount {}", refundUrl, returnNumber, amount);
        @SuppressWarnings("unchecked")
        Map<String, Object> resp = restTemplate.postForObject(refundUrl, req, Map.class);
        return resp;
    }
}
