package com.saasai.service;

import com.saasai.entity.AdminPackageConfig;
import com.saasai.entity.BillingInvoice;
import com.saasai.entity.TransactionRecord;
import com.saasai.entity.User;
import com.saasai.feature.payment.BillingService;
import com.saasai.feature.payment.BillingWebhookRequestDTO;
import com.saasai.feature.payment.MonthlyQuotaPolicy;
import com.saasai.feature.payment.PaymentQrService;
import com.saasai.repository.BillingInvoiceRepository;
import com.saasai.repository.TransactionRecordRepository;
import com.saasai.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BillingServiceTest {
    @Mock
    private BillingInvoiceRepository billingInvoiceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRecordRepository transactionRecordRepository;

    @Mock
    private MonthlyQuotaPolicy monthlyQuotaPolicy;

    @Mock
    private PaymentQrService paymentQrService;

    private BillingService billingService;

    private final String testUserId = "user-uuid-10293";
    private final String testInvoiceId = "invoice-uuid-100";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        billingService = new BillingService(paymentQrService);
        ReflectionTestUtils.setField(billingService, "billingInvoiceRepository", billingInvoiceRepository);
        ReflectionTestUtils.setField(billingService, "userRepository", userRepository);
        ReflectionTestUtils.setField(billingService, "transactionRecordRepository", transactionRecordRepository);
        ReflectionTestUtils.setField(billingService, "monthlyQuotaPolicy", monthlyQuotaPolicy);
    }

    @Test
    void processPaymentWebhook_shouldApplySubscriptionOnceForDuplicateWebhook() {
        AdminPackageConfig config = AdminPackageConfig.builder()
                .packageType("BASIC")
                .packageCategory(AdminPackageConfig.PackageCategory.SUBSCRIPTION)
                .creditLimit(100.0)
                .storageQuotaMb(100L)
                .price(199000L)
                .build();

        User user = User.builder()
                .userId(testUserId)
                .expireDate(LocalDateTime.now().minusDays(1))
                .adminPackageConfig(config)
                .build();

        BillingInvoice invoice = BillingInvoice.builder()
                .invoiceId(testInvoiceId)
                .user(user)
                .adminPackageConfig(config)
                .durationMonths(2)
                .finalAmount(199000L)
                .memoId("memo-100")
                .invoiceType(BillingInvoice.InvoiceType.SUBSCRIPTION)
                .status(BillingInvoice.InvoiceStatus.PENDING)
                .build();

        BillingWebhookRequestDTO webhook = BillingWebhookRequestDTO.builder()
                .content(invoice.getMemoId())
                .amount(BigDecimal.valueOf(invoice.getFinalAmount()))
                .transactionId("bank-tx-100")
                .build();

        when(billingInvoiceRepository.findByMemoId(invoice.getMemoId()))
                .thenReturn(Optional.of(invoice));
        when(userRepository.findById(testUserId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(billingInvoiceRepository.save(any(BillingInvoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionRecordRepository.findByExternalTransactionId("bank-tx-100"))
                .thenReturn(Optional.empty());
        when(transactionRecordRepository.save(any(TransactionRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        billingService.processPaymentWebhook(webhook);

        assertThat(invoice.getStatus()).isEqualTo(BillingInvoice.InvoiceStatus.PAID);
        assertThat(invoice.getPaymentDate()).isNotNull();
        assertThat(user.getExpireDate()).isAfter(LocalDateTime.now().plusMonths(1));
        assertThat(user.getAdminPackageConfig()).isSameAs(config);

        ArgumentCaptor<TransactionRecord> recordCaptor = ArgumentCaptor.forClass(TransactionRecord.class);
        verify(transactionRecordRepository).save(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getInvoiceId()).isEqualTo(testInvoiceId);
        assertThat(recordCaptor.getValue().getExternalTransactionId()).isEqualTo("bank-tx-100");
        assertThat(recordCaptor.getValue().getStatus()).isEqualTo("PAID");
        verify(monthlyQuotaPolicy).allocateSubscriptionCredits(user, config);
        verify(userRepository).save(user);

        billingService.processPaymentWebhook(webhook);

        verify(transactionRecordRepository, times(1)).save(any(TransactionRecord.class));
        verify(monthlyQuotaPolicy, times(1)).allocateSubscriptionCredits(user, config);
        verify(userRepository, times(1)).save(user);
    }
}
