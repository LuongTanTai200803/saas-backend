package com.saasai.repository;

import com.saasai.entity.TransactionRecord;
import com.saasai.entity.User;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@ActiveProfiles("test")
class TransactionRecordRepositoryTest {
    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private TransactionRecordRepository repository;

    @Test
    void selectsOnlyTheAuthenticatedUsersTransactions() {
        User userA = createUser("user-a@example.test");
        User userB = createUser("user-b@example.test");
        entityManager.persist(TransactionRecord.builder().user(userA).invoiceId("00000000-0000-0000-0000-000000000001")
                .memoId("memo-a").amount(new BigDecimal("100000")).status("PAID").build());
        entityManager.persist(TransactionRecord.builder().user(userB).invoiceId("00000000-0000-0000-0000-000000000002")
                .memoId("memo-b").amount(new BigDecimal("200000")).status("PAID").build());
        entityManager.flush();
        entityManager.clear();

        assertEquals(List.of("00000000-0000-0000-0000-000000000001"), repository.findByUser_UserIdOrderByCreatedAtDesc(userA.getUserId())
                .stream().map(TransactionRecord::getInvoiceId).toList());
        assertEquals(List.of("00000000-0000-0000-0000-000000000002"), repository.findByUser_UserIdOrderByCreatedAtDesc(userB.getUserId())
                .stream().map(TransactionRecord::getInvoiceId).toList());
    }

    private User createUser(String email) {
        return entityManager.persist(User.builder().email(email).password("test-only")
                .fullName("Test user").provider("LOCAL").role(User.UserRole.ROLE_USER).build());
    }
}
