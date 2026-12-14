package com.ecommerce.application.catalog;

import static com.ecommerce.application.catalog.CatalogFixtures.ADMIN;
import static com.ecommerce.application.catalog.CatalogFixtures.CLOCK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryProductRepository;
import com.ecommerce.application.support.InMemoryStock;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.shared.DomainValidationException;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CreateProductHandlerTest {

    private final InMemoryProductRepository products = new InMemoryProductRepository();
    private final InMemoryStock stock = new InMemoryStock();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final CreateProductHandler handler = new CreateProductHandler(products, stock, auditLog, CLOCK);

    @Test
    void createsAnActiveProduct() {
        var result = handler.handle(command("lap-1", "999.9"));

        assertThat(result.sku()).isEqualTo("LAP-1");
        assertThat(result.price()).isEqualByComparingTo("999.90");
        assertThat(result.price().scale()).isEqualTo(2);
        assertThat(result.active()).isTrue();
        assertThat(products.findById(result.id())).isPresent();
    }

    @Test
    void registersTheInitialStock() {
        var result = handler.handle(command("LAP-1", "10"));

        assertThat(stock.units(result.id())).isEqualTo(5);
    }

    @Test
    void auditsTheCreationWithTheSku() {
        var result = handler.handle(command("LAP-1", "10"));

        assertThat(auditLog.inTransaction).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.PRODUCT_CREATED);
            assertThat(entry.actor()).isEqualTo(ADMIN);
            assertThat(entry.target()).isEqualTo(AuditTarget.product(result.id()));
            assertThat(entry.details()).isEqualTo(Map.of("sku", "LAP-1", "initialStock", "5"));
        });
    }

    @Test
    void rejectsASkuThatExistsInAnyCase() {
        products.add(CatalogFixtures.product("LAP-1"));

        assertThatThrownBy(() -> handler.handle(command("lap-1", "10"))).isInstanceOf(SkuAlreadyExistsException.class);
        assertThat(auditLog.inTransaction).isEmpty();
    }

    @Test
    void rejectsAPriceWithMoreThanTwoDecimals() {
        assertThatThrownBy(() -> handler.handle(command("LAP-1", "10.999")))
                .isInstanceOf(DomainValidationException.class);
        assertThat(products.saves).isZero();
    }

    private static CreateProductCommand command(String sku, String price) {
        return new CreateProductCommand(ADMIN, sku, "Laptop", null, "Computers", new BigDecimal(price), 5);
    }
}
