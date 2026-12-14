package com.ecommerce.application.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryStock;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.inventory.AdjustmentType;
import com.ecommerce.domain.inventory.InsufficientStockException;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockLimitExceededException;
import com.ecommerce.domain.shared.DomainValidationException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdjustStockHandlerTest {

    private static final UserId ADMIN = UserId.newId();

    private final InMemoryStock stock = new InMemoryStock();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final AdjustStockHandler handler = new AdjustStockHandler(stock, stock, auditLog,
            Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC));
    private final ProductId product = ProductId.newId();

    @BeforeEach
    void registerTheProduct() {
        stock.register(product, new StockLevel(10));
    }

    @Test
    void addsUnitsAndReturnsTheNewStock() {
        var result = handler.handle(command(product, AdjustmentType.INCREASE, 5));

        assertThat(result.stock()).isEqualTo(15);
    }

    @Test
    void removesUnits() {
        var result = handler.handle(command(product, AdjustmentType.DECREASE, 10));

        assertThat(result.stock()).isZero();
    }

    @Test
    void auditsTheAdjustment() {
        handler.handle(command(product, AdjustmentType.DECREASE, 3));

        assertThat(auditLog.inTransaction).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.STOCK_ADJUSTED);
            assertThat(entry.actor()).isEqualTo(ADMIN);
            assertThat(entry.target()).isEqualTo(AuditTarget.product(product));
            assertThat(entry.details()).isEqualTo(Map.of("type", "DECREASE", "quantity", "3", "stock", "7"));
        });
    }

    @Test
    void rejectsRemovingMoreThanThereIs() {
        assertThatThrownBy(() -> handler.handle(command(product, AdjustmentType.DECREASE, 11)))
                .isInstanceOf(InsufficientStockException.class);
        assertThat(stock.units(product)).isEqualTo(10);
        assertThat(auditLog.inTransaction).isEmpty();
    }

    @Test
    void rejectsGoingAboveTheLimit() {
        assertThatThrownBy(() -> handler.handle(command(product, AdjustmentType.INCREASE, StockLevel.MAX_UNITS)))
                .isInstanceOf(StockLimitExceededException.class);
        assertThat(stock.units(product)).isEqualTo(10);
        assertThat(auditLog.inTransaction).isEmpty();
    }

    @Test
    void rejectsAnUnknownProduct() {
        assertThatThrownBy(() -> handler.handle(command(ProductId.newId(), AdjustmentType.INCREASE, 1)))
                .isInstanceOf(StockNotFoundException.class);
        assertThat(auditLog.inTransaction).isEmpty();
    }

    @Test
    void rejectsAZeroQuantity() {
        assertThatThrownBy(() -> handler.handle(command(product, AdjustmentType.INCREASE, 0)))
                .isInstanceOf(DomainValidationException.class);
    }

    private static AdjustStockCommand command(ProductId productId, AdjustmentType type, int quantity) {
        return new AdjustStockCommand(ADMIN, productId, type, quantity);
    }
}
