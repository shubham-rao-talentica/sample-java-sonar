package com.example.OrderAndReturnManagementSystem.service;

import com.example.OrderAndReturnManagementSystem.model.Order;
import com.example.OrderAndReturnManagementSystem.model.OrderItem;
import com.example.OrderAndReturnManagementSystem.model.OrderState;
import com.example.OrderAndReturnManagementSystem.model.ReturnRequest;
import com.example.OrderAndReturnManagementSystem.model.ReturnState;
import com.example.OrderAndReturnManagementSystem.repository.OrderRepository;
import com.example.OrderAndReturnManagementSystem.repository.ReturnRequestRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Service that encapsulates order lifecycle management and business rules.
 *
 * Responsibilities:
 * - Create orders and compute totals
 * - Enforce order state transitions (PENDING_PAYMENT -> PAID -> PROCESSING_IN_WAREHOUSE -> SHIPPED -> DELIVERED)
 * - Allow cancellation from PENDING_PAYMENT and PAID (before processing)
 * - Record state change logs via {@link StateChangeLogService}
 * - Trigger invoice generation when order transitions to SHIPPED
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final StateChangeLogService logService;
    private final InvoiceService invoiceService;
    private final ReturnRequestRepository returnRequestRepository;

    public OrderService(OrderRepository orderRepository, StateChangeLogService logService, InvoiceService invoiceService, ReturnRequestRepository returnRequestRepository) {
        this.orderRepository = orderRepository;
        this.logService = logService;
        this.invoiceService = invoiceService;
        this.returnRequestRepository = returnRequestRepository;
    }

    /**
     * Create and persist a new order. The method assigns an orderNumber, timestamps and computes totals
     * from the provided items.
     *
     * @param order incoming order with items and customer information
     * @return persisted Order with id, orderNumber and computed totals
     */
    public Order createOrder(Order order) {
        order.setOrderNumber(UUID.randomUUID().toString());
        order.setCreatedAt(Instant.now());
        order.setUpdatedAt(Instant.now());
        order.setState(OrderState.PENDING_PAYMENT);
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : order.getItems()) {
            item.setOrder(order);
            if (item.getUnitPrice() != null && item.getQuantity() != null) {
                item.setTotalPrice(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
                total = total.add(item.getTotalPrice());
            }
        }
        order.setTotalAmount(total);
        return orderRepository.save(order);
    }

    /**
     * Fetch an order by id (throws RuntimeException if not found).
     *
     * @param id order id
     * @return the Order
     */
    public Order getOrder(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> new RuntimeException("Order not found"));
    }

    /**
     * Attempt to transition the order to the given target state. This method validates allowed transitions
     * and records the state change. It also triggers side effects (invoice generation) when the order moves
     * to SHIPPED.
     *
     * Allowed transitions enforced here:
     * - PENDING_PAYMENT -> PAID | CANCELLED
     * - PAID -> PROCESSING_IN_WAREHOUSE | CANCELLED (if not yet processed)
     * - PROCESSING_IN_WAREHOUSE -> SHIPPED
     * - SHIPPED -> DELIVERED
     *
     * @param orderId id of the order to change
     * @param targetState desired state
     * @param changedBy who initiated the change
     * @param note optional note for the state change log
     * @return updated Order after transition
     */
    public Order transitionOrderState(Long orderId, OrderState targetState, String changedBy, String note) {
        Order order = getOrder(orderId);
        OrderState from = order.getState();

        // validate transitions
        if (from == OrderState.PENDING_PAYMENT) {
            if (targetState != OrderState.PAID && targetState != OrderState.CANCELLED) {
                throw new IllegalStateException("Invalid transition from PENDING_PAYMENT to " + targetState);
            }
        } else if (from == OrderState.PAID) {
            if (targetState != OrderState.PROCESSING_IN_WAREHOUSE && targetState != OrderState.CANCELLED) {
                throw new IllegalStateException("Invalid transition from PAID to " + targetState);
            }
        } else if (from == OrderState.PROCESSING_IN_WAREHOUSE) {
            if (targetState != OrderState.SHIPPED) {
                throw new IllegalStateException("Invalid transition from PROCESSING_IN_WAREHOUSE to " + targetState);
            }
        } else if (from == OrderState.SHIPPED) {
            if (targetState != OrderState.DELIVERED) {
                throw new IllegalStateException("Invalid transition from SHIPPED to " + targetState);
            }
        } else if (from == OrderState.DELIVERED) {
            throw new IllegalStateException("No transitions allowed from DELIVERED via this method; initiate returns separately");
        }

        order.setState(targetState);
        order.setUpdatedAt(Instant.now());
        if (targetState == OrderState.SHIPPED) {
            order.setShippedAt(Instant.now());
        }
        if (targetState == OrderState.DELIVERED) {
            order.setDeliveredAt(Instant.now());
        }

        Order saved = orderRepository.save(order);
        logService.record("ORDER", saved.getId(), from == null ? "" : from.name(), targetState.name(), changedBy, note);

        if (targetState == OrderState.SHIPPED) {
            invoiceService.generateInvoiceAsync(saved.getId());
        }

        return saved;
    }

    /**
     * Initiate a return for an order that is in DELIVERED state. Creates a ReturnRequest and logs it.
     *
     * @param orderId id of the order to return (must be DELIVERED)
     * @param reason reason for return
     * @param requestedBy user who requested the return
     * @return created ReturnRequest
     */
    public ReturnRequest initiateReturn(Long orderId, String reason, String requestedBy) {
        Order order = getOrder(orderId);
        if (order.getState() != OrderState.DELIVERED) {
            throw new IllegalStateException("Return can only be initiated for DELIVERED orders");
        }
        ReturnRequest rr = new ReturnRequest();
        rr.setReturnNumber(UUID.randomUUID().toString());
        rr.setOrder(order);
        rr.setReason(reason);
        rr.setRequestedBy(requestedBy);
        rr.setCreatedAt(Instant.now());
        rr.setState(ReturnState.REQUESTED);
        // for simplicity refund amount = order total
        rr.setRefundAmount(order.getTotalAmount());
        ReturnRequest saved = returnRequestRepository.save(rr);
        logService.record("RETURN", saved.getId(), "", saved.getState().name(), requestedBy, "Return requested");
        return saved;
    }
}

