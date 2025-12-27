package com.example.OrderAndReturnManagementSystem.service;

import com.example.OrderAndReturnManagementSystem.model.Order;
import com.example.OrderAndReturnManagementSystem.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

/**
 * Service responsible for generating invoices for orders. Currently generates a simple text invoice
 * and saves it under the configured invoices directory. The generation runs asynchronously on the
 * configured task executor when invoked via {@link #generateInvoiceAsync(Long)}.
 */
@Service
public class InvoiceService {

    private static final Logger log = LoggerFactory.getLogger(InvoiceService.class);

    private final OrderRepository orderRepository;
    private final String invoicesDir;

    public InvoiceService(OrderRepository orderRepository, @Value("${app.invoices.dir:./invoices}") String invoicesDir) {
        this.orderRepository = orderRepository;
        this.invoicesDir = invoicesDir;
    }

    /**
     * Asynchronously generate an invoice for the given order id. The method looks up the order and
     * writes a simple text invoice file. On success it updates the order with the invoice path.
     *
     * @param orderId the id of the order to generate invoice for
     */
    @Async("taskExecutor")
    public void generateInvoiceAsync(Long orderId) {
        orderRepository.findById(orderId).ifPresent(order -> {
            try {
                generateTextInvoice(order);
            } catch (IOException e) {
                log.error("Failed to generate invoice for order {}", order.getOrderNumber(), e);
            }
        });
    }

    private void generateTextInvoice(Order order) throws IOException {
        Files.createDirectories(Path.of(invoicesDir));
        String filename = String.format("invoice-%s-%s.txt", order.getOrderNumber(), UUID.randomUUID());
        Path out = Path.of(invoicesDir, filename);

        StringBuilder sb = new StringBuilder();
        sb.append("Invoice\n");
        sb.append("Order: ").append(order.getOrderNumber()).append("\n");
        sb.append("Customer: ").append(order.getCustomerId()).append("\n");
        sb.append("Created: ").append(order.getCreatedAt() == null ? "-" : order.getCreatedAt().toString()).append("\n");
        sb.append("Shipped: ").append(order.getShippedAt() == null ? "-" : order.getShippedAt().toString()).append("\n");
        sb.append("Delivered: ").append(order.getDeliveredAt() == null ? "-" : order.getDeliveredAt().toString()).append("\n");
        sb.append("Total: ").append(order.getTotalAmount() == null ? BigDecimal.ZERO : order.getTotalAmount().toString()).append("\n\n");
        sb.append("Items:\n");
        if (order.getItems() != null) {
            order.getItems().forEach(i -> sb.append(" - ").append(i.getName() == null ? i.getSku() : i.getName())
                    .append(" x").append(i.getQuantity() == null ? 0 : i.getQuantity())
                    .append(" @ ").append(i.getUnitPrice() == null ? "0" : i.getUnitPrice().toString())
                    .append(" = ").append(i.getTotalPrice() == null ? "0" : i.getTotalPrice().toString()).append("\n"));
        }

        Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);

        order.setInvoicePath(out.toAbsolutePath().toString());
        order.setUpdatedAt(Instant.now());
        orderRepository.save(order);
        log.info("Generated invoice {} for order {}", out.toAbsolutePath(), order.getOrderNumber());
    }
}
