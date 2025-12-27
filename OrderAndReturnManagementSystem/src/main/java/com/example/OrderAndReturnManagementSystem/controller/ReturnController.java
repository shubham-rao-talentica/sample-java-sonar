package com.example.OrderAndReturnManagementSystem.controller;

import com.example.OrderAndReturnManagementSystem.model.ReturnRequest;
import com.example.OrderAndReturnManagementSystem.service.OrderService;
import com.example.OrderAndReturnManagementSystem.service.ReturnService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controller exposing endpoints to manage return requests for delivered orders.
 *
 * Supported flows:
 * - POST /api/orders/{orderId}/returns : create/submit a return request for a delivered order
 * - GET  /api/returns/{id}            : fetch a return request
 * - POST /api/returns/{id}/approve    : manager approves a requested return
 * - POST /api/returns/{id}/reject     : manager rejects a requested return
 * - POST /api/returns/{id}/in-transit : mark an approved return as shipped by customer
 * - POST /api/returns/{id}/received   : mark an in-transit return as received at warehouse
 * - POST /api/returns/{id}/complete   : complete the return and queue refund
 *
 * The controller delegates validation and state transition enforcement to {@link ReturnService}
 * and uses {@link OrderService} to initiate returns when applicable.
 */
@RestController
public class ReturnController {

    private final OrderService orderService;
    private final ReturnService returnService;

    public ReturnController(OrderService orderService, ReturnService returnService) {
        this.orderService = orderService;
        this.returnService = returnService;
    }

    /**
     * Initiate a return for an order. The order must be in DELIVERED state.
     * Request body example: { "reason": "changed mind", "requestedBy": "customer123" }
     *
     * @param orderId id of the delivered order
     * @param body map containing 'reason' and optional 'requestedBy'
     * @return created ReturnRequest
     */
    @PostMapping("/api/orders/{orderId}/returns")
    public ResponseEntity<ReturnRequest> initiateReturn(@PathVariable Long orderId, @RequestBody Map<String, String> body) {
        String reason = body.getOrDefault("reason", "");
        String requestedBy = body.getOrDefault("requestedBy", "customer");
        ReturnRequest rr = orderService.initiateReturn(orderId, reason, requestedBy);
        return ResponseEntity.ok(rr);
    }

    /**
     * Get a return request by id.
     *
     * @param id return request id
     * @return the ReturnRequest
     */
    @GetMapping("/api/returns/{id}")
    public ResponseEntity<ReturnRequest> getReturn(@PathVariable Long id) {
        return ResponseEntity.ok(returnService.getReturn(id));
    }

    /**
     * Approve a requested return (manager action).
     * Request body example: { "managerId": "mgr1", "note": "ok" }
     *
     * @param id return request id
     * @param body contains managerId and optional note
     * @return updated ReturnRequest
     */
    @PostMapping("/api/returns/{id}/approve")
    public ResponseEntity<ReturnRequest> approve(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String managerId = body.getOrDefault("managerId", "manager");
        String note = body.getOrDefault("note", "");
        return ResponseEntity.ok(returnService.approve(id, managerId, note));
    }

    /**
     * Reject a requested return (manager action).
     *
     * @param id return request id
     * @param body contains managerId and optional note
     * @return updated ReturnRequest
     */
    @PostMapping("/api/returns/{id}/reject")
    public ResponseEntity<ReturnRequest> reject(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String managerId = body.getOrDefault("managerId", "manager");
        String note = body.getOrDefault("note", "");
        return ResponseEntity.ok(returnService.reject(id, managerId, note));
    }

    /**
     * Mark an approved return as IN_TRANSIT when the customer ships the item back.
     *
     * @param id return request id
     * @param body contains 'by' and optional 'note'
     * @return updated ReturnRequest
     */
    @PostMapping("/api/returns/{id}/in-transit")
    public ResponseEntity<ReturnRequest> inTransit(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String by = body.getOrDefault("by", "customer");
        String note = body.getOrDefault("note", "");
        return ResponseEntity.ok(returnService.markInTransit(id, by, note));
    }

    /**
     * Mark a return as RECEIVED by warehouse.
     *
     * @param id return request id
     * @param body contains 'by' and optional 'note'
     * @return updated ReturnRequest
     */
    @PostMapping("/api/returns/{id}/received")
    public ResponseEntity<ReturnRequest> received(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String by = body.getOrDefault("by", "warehouse");
        String note = body.getOrDefault("note", "");
        return ResponseEntity.ok(returnService.markReceived(id, by, note));
    }

    /**
     * Complete the return and queue the refund. This moves the return to COMPLETED and then the
     * {@link com.example.OrderAndReturnManagementSystem.service.RefundService} will handle the refund asynchronously.
     *
     * @param id return request id
     * @param body contains 'by' and optional 'note'
     * @return updated ReturnRequest
     */
    @PostMapping("/api/returns/{id}/complete")
    public ResponseEntity<ReturnRequest> complete(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String by = body.getOrDefault("by", "system");
        String note = body.getOrDefault("note", "");
        return ResponseEntity.ok(returnService.complete(id, by, note));
    }
}
