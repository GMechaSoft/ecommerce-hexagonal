package com.ecommerce.application.inventory;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.inventory.InsufficientStockException;
import com.ecommerce.domain.inventory.StockLimitExceededException;
import com.ecommerce.domain.inventory.StockReader;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.inventory.StockSummary;
import com.ecommerce.domain.shared.Quantity;
import java.time.Clock;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

public class AdjustStockHandler {

    private final StockRepository stock;
    private final StockReader reader;
    private final AuditLog auditLog;
    private final Clock clock;

    public AdjustStockHandler(StockRepository stock, StockReader reader, AuditLog auditLog, Clock clock) {
        this.stock = stock;
        this.reader = reader;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    /** Returns the stock left after the adjustment. */
    @Transactional
    public StockResult handle(AdjustStockCommand command) {
        var productId = command.productId();
        var quantity = new Quantity(command.quantity());
        // Checked first so that a false from the repository can only mean a broken stock rule (422),
        // never an unknown product (404).
        current(productId);
        switch (command.type()) {
            case INCREASE -> {
                if (!stock.increase(productId, quantity)) {
                    throw new StockLimitExceededException(productId);
                }
            }
            case DECREASE -> {
                if (!stock.decrease(productId, quantity)) {
                    throw new InsufficientStockException(productId);
                }
            }
        }
        var after = current(productId);
        auditLog.record(AuditEntry.of(clock.instant(), command.requestedBy(), AuditAction.STOCK_ADJUSTED,
                AuditTarget.product(productId), Map.of("type", command.type().name(),
                        "quantity", String.valueOf(quantity.units()), "stock", String.valueOf(after.stock().units()))));
        return StockResult.from(after);
    }

    private StockSummary current(ProductId productId) {
        return reader.findByProductId(productId).orElseThrow(() -> new StockNotFoundException(productId));
    }
}
