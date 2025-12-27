package com.example.OrderAndReturnManagementSystem.controller;

import com.example.OrderAndReturnManagementSystem.model.Order;
import com.example.OrderAndReturnManagementSystem.model.OrderItem;
import com.example.OrderAndReturnManagementSystem.model.OrderState;
import com.example.OrderAndReturnManagementSystem.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller that exposes order-related endpoints.
 *
 * API flow implemented here:
 * - POST /api/orders : create a new order (initial state PENDING_PAYMENT)
 * - GET  /api/orders/{id} : fetch an order by id
 * - POST /api/orders/{id}/transition : request a state transition for the order
 *
 * The controller delegates business logic to {@link OrderService} which enforces state transitions
 * and triggers asynchronous jobs (invoice generation) when appropriate.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * Create a new order. The request body should contain an Order JSON.
     * The created order will be persisted with state PENDING_PAYMENT and a generated orderNumber.
     *
     * @param order the incoming order payload (items, customerId, shippingAddress, etc.)
     * @return the persisted Order with generated id, orderNumber and computed totals
     */
    @PostMapping
    public ResponseEntity<Order> createOrder(@RequestBody Order order) {
        Order saved = orderService.createOrder(order);
        return ResponseEntity.ok(saved);
    }

    /**
     * Fetch an order by id.
     *
     * @param id the order id
     * @return the Order if found, otherwise a 500/exception (service throws if not found)
     */
    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrder(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrder(id));
    }

    /**
     * Request a state transition for an existing order.
     *
     * Request body example: { "targetState": "SHIPPED", "changedBy": "user123", "note": "packed" }
     * The controller converts the targetState string into {@link OrderState} and calls the service to
     * perform validation and the transition. If the transition triggers side effects (e.g. SHIPPED -> invoice
     * generation), those are handled asynchronously by the service.
     *
     * @param id the order id
     * @param body a map containing at minimum 'targetState', optional 'changedBy' and 'note'
     * @return the updated Order after successful transition
     */
    @PostMapping("/{id}/transition")
    public ResponseEntity<Order> transition(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String target = body.get("targetState");
        String changedBy = body.getOrDefault("changedBy", "system");
        String note = body.getOrDefault("note", "");
        OrderState state = OrderState.valueOf(target);
        Order updated = orderService.transitionOrderState(id, state, changedBy, note);
        return ResponseEntity.ok(updated);
    }

}
