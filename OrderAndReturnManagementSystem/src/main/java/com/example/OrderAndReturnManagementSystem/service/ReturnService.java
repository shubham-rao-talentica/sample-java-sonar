package com.example.OrderAndReturnManagementSystem.service;

import com.example.OrderAndReturnManagementSystem.model.ReturnRequest;
import com.example.OrderAndReturnManagementSystem.model.ReturnState;
import com.example.OrderAndReturnManagementSystem.repository.ReturnRequestRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Service implementing the multi-step return workflow for orders.
 *
 * Return lifecycle:
 * REQUESTED -> APPROVED/REJECTED -> IN_TRANSIT -> RECEIVED -> COMPLETED
 *
 * This service enforces allowed transitions and records state changes using {@link StateChangeLogService}.
 * When a return is completed, the {@link RefundService} is used to asynchronously process the refund.
 */
@Service
public class ReturnService {

    private final ReturnRequestRepository repository;
    private final StateChangeLogService logService;
    private final RefundService refundService;

    public ReturnService(ReturnRequestRepository repository, StateChangeLogService logService, RefundService refundService) {
        this.repository = repository;
        this.logService = logService;
        this.refundService = refundService;
    }

    /**
     * Fetch a ReturnRequest by id.
     *
     * @param id id of the return request
     * @return the ReturnRequest
     */
    public ReturnRequest getReturn(Long id) {
        return repository.findById(id).orElseThrow(() -> new RuntimeException("Return not found"));
    }

    /**
     * Approve a REQUESTED return. Sets state to APPROVED and records audit log.
     *
     * @param id return request id
     * @param managerId id of the manager approving
     * @param note optional note
     * @return updated ReturnRequest
     */
    public ReturnRequest approve(Long id, String managerId, String note) {
        ReturnRequest rr = getReturn(id);
        if (rr.getState() != ReturnState.REQUESTED) {
            throw new IllegalStateException("Can only approve from REQUESTED");
        }
        ReturnState from = rr.getState();
        rr.setState(ReturnState.APPROVED);
        rr.setProcessedAt(Instant.now());
        ReturnRequest saved = repository.save(rr);
        logService.record("RETURN", saved.getId(), from.name(), saved.getState().name(), managerId, note);
        return saved;
    }

    /**
     * Reject a REQUESTED return. Sets state to REJECTED and records audit log.
     *
     * @param id return request id
     * @param managerId id of the manager rejecting
     * @param note optional note
     * @return updated ReturnRequest
     */
    public ReturnRequest reject(Long id, String managerId, String note) {
        ReturnRequest rr = getReturn(id);
        if (rr.getState() != ReturnState.REQUESTED) {
            throw new IllegalStateException("Can only reject from REQUESTED");
        }
        ReturnState from = rr.getState();
        rr.setState(ReturnState.REJECTED);
        rr.setProcessedAt(Instant.now());
        ReturnRequest saved = repository.save(rr);
        logService.record("RETURN", saved.getId(), from.name(), saved.getState().name(), managerId, note);
        return saved;
    }

    /**
     * Mark an approved return as IN_TRANSIT when the customer ships the item back.
     *
     * @param id return request id
     * @param by who marked this transition
     * @param note optional note
     * @return updated ReturnRequest
     */
    public ReturnRequest markInTransit(Long id, String by, String note) {
        ReturnRequest rr = getReturn(id);
        if (rr.getState() != ReturnState.APPROVED) {
            throw new IllegalStateException("Can only mark IN_TRANSIT from APPROVED");
        }
        ReturnState from = rr.getState();
        rr.setState(ReturnState.IN_TRANSIT);
        ReturnRequest saved = repository.save(rr);
        logService.record("RETURN", saved.getId(), from.name(), saved.getState().name(), by, note);
        return saved;
    }

    /**
     * Mark an in-transit return as RECEIVED when warehouse confirms receipt.
     *
     * @param id return request id
     * @param by who recorded receipt
     * @param note optional note
     * @return updated ReturnRequest
     */
    public ReturnRequest markReceived(Long id, String by, String note) {
        ReturnRequest rr = getReturn(id);
        if (rr.getState() != ReturnState.IN_TRANSIT) {
            throw new IllegalStateException("Can only mark RECEIVED from IN_TRANSIT");
        }
        ReturnState from = rr.getState();
        rr.setState(ReturnState.RECEIVED);
        ReturnRequest saved = repository.save(rr);
        logService.record("RETURN", saved.getId(), from.name(), saved.getState().name(), by, note);
        return saved;
    }

    /**
     * Complete the return: move from RECEIVED -> COMPLETED and queue the refund asynchronously.
     *
     * @param id return request id
     * @param by who completed the return
     * @param note optional note
     * @return updated ReturnRequest
     */
    public ReturnRequest complete(Long id, String by, String note) {
        ReturnRequest rr = getReturn(id);
        if (rr.getState() != ReturnState.RECEIVED) {
            throw new IllegalStateException("Can only COMPLETE from RECEIVED");
        }
        ReturnState from = rr.getState();
        rr.setState(ReturnState.COMPLETED);
        ReturnRequest saved = repository.save(rr);
        logService.record("RETURN", saved.getId(), from.name(), saved.getState().name(), by, note);

        // queue refund
        refundService.processRefundAsync(saved.getId());

        return saved;
    }
}
