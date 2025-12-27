package com.example.OrderAndReturnManagementSystem.service;

import com.example.OrderAndReturnManagementSystem.model.ReturnRequest;
import com.example.OrderAndReturnManagementSystem.model.ReturnState;
import com.example.OrderAndReturnManagementSystem.repository.ReturnRequestRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * Service responsible for processing refunds for completed returns. Refunds are executed asynchronously
 * via {@link #processRefundAsync(Long)} which calls an external payment gateway client.
 *
 * On successful refund the return request is updated with refund metadata and a state change to REFUNDED is recorded.
 */
@Service
public class RefundService {

    private final PaymentGatewayClient paymentGatewayClient;
    private final ReturnRequestRepository returnRequestRepository;
    private final StateChangeLogService logService;

    public RefundService(PaymentGatewayClient paymentGatewayClient, ReturnRequestRepository returnRequestRepository, StateChangeLogService logService) {
        this.paymentGatewayClient = paymentGatewayClient;
        this.returnRequestRepository = returnRequestRepository;
        this.logService = logService;
    }

    /**
     * Asynchronously call the payment gateway to execute a refund for the given return request id.
     * If refund succeeds the return record is updated with transaction id and state is set to REFUNDED.
     *
     * @param returnRequestId id of the ReturnRequest to refund
     */
    @Async("taskExecutor")
    public void processRefundAsync(Long returnRequestId) {
        returnRequestRepository.findById(returnRequestId).ifPresent(rr -> {
            try {
                BigDecimal amount = rr.getRefundAmount() == null ? BigDecimal.ZERO : rr.getRefundAmount();
                Map<String, Object> resp = paymentGatewayClient.refund(rr.getReturnNumber(), amount);
                if (resp != null && "SUCCESS".equalsIgnoreCase((String) resp.get("status"))) {
                    rr.setRefundTransactionId((String) resp.get("transactionId"));
                    rr.setRefundProcessedAt(Instant.now());
                    rr.setState(ReturnState.REFUNDED);
                    returnRequestRepository.save(rr);
                    logService.record("RETURN", rr.getId(), ReturnState.COMPLETED.name(), ReturnState.REFUNDED.name(), "system", "Refund processed");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}
