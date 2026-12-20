package com.saasai.service;

import com.saasai.entity.TransactionRecord;
import com.saasai.feature.payment.TransactionDTO;
import com.saasai.repository.TransactionRecordRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserPaymentTransactionsTest {
    @Mock
    private TransactionRecordRepository transactions;

    @InjectMocks
    private UserService service;

    @Test
    void returnsOnlyTransactionsSelectedForTheRequestedUser() {
        TransactionRecord transaction = TransactionRecord.builder()
                .id(1L).invoiceId("invoice-a").externalTransactionId("payment-a")
                .amount(new BigDecimal("125000")).status("PAID")
                .createdAt(LocalDateTime.of(2026, 12, 1, 10, 0))
                .build();
        when(transactions.findByUser_UserIdOrderByCreatedAtDesc("user-a"))
                .thenReturn(List.of(transaction));
        when(transactions.findByUser_UserIdOrderByCreatedAtDesc("user-b"))
                .thenReturn(List.of());

        List<TransactionDTO> userA = service.getPaymentTransactions("user-a");
        List<TransactionDTO> userB = service.getPaymentTransactions("user-b");

        assertEquals(1, userA.size());
        assertEquals("invoice-a", userA.get(0).invoiceId());
        assertEquals(125000L, userA.get(0).amount());
        assertEquals(List.of(), userB);
        verify(transactions).findByUser_UserIdOrderByCreatedAtDesc("user-a");
        verify(transactions).findByUser_UserIdOrderByCreatedAtDesc("user-b");
    }
}
