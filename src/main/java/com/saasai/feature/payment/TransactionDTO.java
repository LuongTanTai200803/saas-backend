package com.saasai.feature.payment;

import com.saasai.entity.TransactionRecord;
import java.time.LocalDateTime;

public record TransactionDTO(
    Long id,
    String invoiceId,
    String externalTransactionId,
    Long amount,
    String status,
    LocalDateTime createdAt,
    String userId,
    String memoId
) {
    public static TransactionDTO from(TransactionRecord transaction) {
        return new TransactionDTO(
                transaction.getId(),
                transaction.getInvoiceId(),
                transaction.getExternalTransactionId(),
                transaction.getAmount() != null ? transaction.getAmount().longValue() : null,
                transaction.getStatus(),
                transaction.getCreatedAt(),
                transaction.getUser() != null ? transaction.getUser().getUserId() : null,
                transaction.getMemoId()
        );
    }
}