package com.example.OrderAndReturnManagementSystem.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mock payment gateway endpoints used by the application during local development and tests.
 * The refund endpoint simulates a successful refund response with a transaction id.
 */
@RestController
public class MockPaymentController {

    /**
     * Simulate refund processing and return a success response.
     *
     * Request body example: { "returnNumber": "...", "amount": 100.00 }
     * Response: {
     *   "status": "SUCCESS",
     *   "transactionId": "...",
     *   "requested": { ... }
     * }
     *
     * @param body incoming refund request
     * @return simulated refund response
     */
    @PostMapping("/mock/payment/refund")
    public ResponseEntity<Map<String, Object>> refund(@RequestBody Map<String, Object> body) {
        // simulate processing
        Map<String, Object> resp = new HashMap<>();
        resp.put("status", "SUCCESS");
        resp.put("transactionId", UUID.randomUUID().toString());
        resp.put("requested", body);
        return ResponseEntity.ok(resp);
    }
}
