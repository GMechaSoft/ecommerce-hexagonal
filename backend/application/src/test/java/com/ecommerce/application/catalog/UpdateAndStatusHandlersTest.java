package com.ecommerce.application.catalog;

import static com.ecommerce.application.catalog.CatalogFixtures.ADMIN;
import static com.ecommerce.application.catalog.CatalogFixtures.CLOCK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryProductRepository;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class UpdateAndStatusHandlersTest {

    private final InMemoryProductRepository products = new InMemoryProductRepository();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final Product laptop = products.add(CatalogFixtures.product("LAP-1"));

    @Test
    void updatesTheEditableDataAndAuditsIt() {
        var handler = new UpdateProductHandler(products, auditLog, CLOCK);

        var result = handler.handle(new UpdateProductCommand(ADMIN, laptop.id(), "Laptop Pro", "Faster", "Computers",
                new BigDecimal("1200")));

        assertThat(result.name()).isEqualTo("Laptop Pro");
        assertThat(result.sku()).isEqualTo("LAP-1");
        assertThat(products.saves).isEqualTo(1);
        assertThat(auditLog.inTransaction).singleElement()
                .satisfies(entry -> assertThat(entry.action()).isEqualTo(AuditAction.PRODUCT_UPDATED));
    }

    @Test
    void updatingAnUnknownProductIsNotFound() {
        var handler = new UpdateProductHandler(products, auditLog, CLOCK);

        assertThatThrownBy(() -> handler.handle(new UpdateProductCommand(ADMIN, ProductId.newId(), "X", null, "Y",
                BigDecimal.ONE))).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void deactivatesAndAuditsIt() {
        var handler = new ChangeProductStatusHandler(products, auditLog, CLOCK);

        var result = handler.handle(new ChangeProductStatusCommand(ADMIN, laptop.id(), false));

        assertThat(result.active()).isFalse();
        assertThat(auditLog.inTransaction).singleElement()
                .satisfies(entry -> assertThat(entry.action()).isEqualTo(AuditAction.PRODUCT_DEACTIVATED));
    }

    @Test
    void reactivatesADeactivatedProduct() {
        laptop.deactivate();
        var handler = new ChangeProductStatusHandler(products, auditLog, CLOCK);

        assertThat(handler.handle(new ChangeProductStatusCommand(ADMIN, laptop.id(), true)).active()).isTrue();
        assertThat(auditLog.inTransaction).singleElement()
                .satisfies(entry -> assertThat(entry.action()).isEqualTo(AuditAction.PRODUCT_ACTIVATED));
    }

    @Test
    void askingForTheCurrentStatusChangesNothing() {
        var handler = new ChangeProductStatusHandler(products, auditLog, CLOCK);

        handler.handle(new ChangeProductStatusCommand(ADMIN, laptop.id(), true));

        assertThat(products.saves).isZero();
        assertThat(auditLog.inTransaction).isEmpty();
    }
}
