package com.ecommerce.persistence.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditRecord;
import com.ecommerce.domain.audit.AuditSearchCriteria;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.audit.AuditTrailReader;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

/**
 * The audit query against PostgreSQL. Entries are dated in 2001, before anything other tests
 * may have committed, and every search is limited to that year.
 */
@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaAuditTrailReaderTest {

    private static final Instant START = Instant.parse("2001-01-01T00:00:00Z");
    private static final Instant END = Instant.parse("2002-01-01T00:00:00Z");
    private static final PageRequest PAGE = new PageRequest(0, 20);

    @Autowired
    private AuditTrailReader reader;

    @Autowired
    private AuditLog auditLog;

    @Autowired
    private UserRepository users;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void readsBackAnEntryWithItsActorEmailTargetAndDetails() {
        var admin = user("admin@example.com");
        var product = ProductId.newId();
        var entry = record(admin, AuditAction.STOCK_ADJUSTED, AuditTarget.product(product), at(1),
                Map.of("type", "INCREASE", "quantity", "3", "note", "quote \" and \\ slash"));

        var page = reader.search(new AuditSearchCriteria(null, null, START, END), PAGE);

        assertThat(page.items()).containsExactly(new AuditRecord(entry.id(), entry.occurredAt(), admin,
                new Email("admin@example.com"), AuditAction.STOCK_ADJUSTED, AuditTarget.product(product),
                entry.details()));
    }

    @Test
    void anEntryWithoutActorTargetOrDetailsHasThemEmpty() {
        var entry = record(null, AuditAction.LOGIN_FAILED, null, at(1), Map.of());

        assertThat(reader.search(new AuditSearchCriteria(null, null, START, END), PAGE).items()).containsExactly(
                new AuditRecord(entry.id(), entry.occurredAt(), null, null, AuditAction.LOGIN_FAILED, null, Map.of()));
    }

    @Test
    void filtersByActorActionAndDatesMostRecentFirst() {
        var ana = user("ana@example.com");
        var bob = user("bob@example.com");
        var first = record(ana, AuditAction.ORDER_PLACED, null, at(1), Map.of());
        var second = record(ana, AuditAction.ORDER_PLACED, null, at(2), Map.of());
        record(ana, AuditAction.LOGIN_SUCCEEDED, null, at(3), Map.of());
        record(bob, AuditAction.ORDER_PLACED, null, at(4), Map.of());

        var anasOrders = reader.search(new AuditSearchCriteria(ana, AuditAction.ORDER_PLACED, START, END), PAGE);
        assertThat(anasOrders.items()).extracting(AuditRecord::id).containsExactly(second.id(), first.id());
        assertThat(anasOrders.totalItems()).isEqualTo(2);

        var fromTheSecondDay = reader.search(new AuditSearchCriteria(null, null, at(2), at(4)), PAGE);
        assertThat(fromTheSecondDay.items()).extracting(AuditRecord::occurredAt).containsExactly(at(3), at(2));
    }

    @Test
    void pagesTheResults() {
        for (var day = 1; day <= 3; day++) {
            record(null, AuditAction.LOGIN_FAILED, null, at(day), Map.of("attempt", String.valueOf(day)));
        }

        var second = reader.search(new AuditSearchCriteria(null, null, START, END), new PageRequest(1, 2));

        assertThat(second.items()).singleElement().extracting(AuditRecord::details)
                .isEqualTo(Map.of("attempt", "1"));
        assertThat(second.totalItems()).isEqualTo(3);
    }

    private AuditEntry record(@Nullable UserId actor, AuditAction action, @Nullable AuditTarget target, Instant at,
                              Map<String, String> details) {
        var entry = new AuditEntry(UUID.randomUUID(), at, actor, action, target, details);
        auditLog.record(entry);
        entityManager.flush();
        return entry;
    }

    private UserId user(String email) {
        var user = User.create(new Email(email), "User", new PasswordHash("{bcrypt}hash"), Role.ADMIN, START);
        users.save(user);
        return user.id();
    }

    private static Instant at(int day) {
        return START.plus(Duration.ofDays(day));
    }
}
