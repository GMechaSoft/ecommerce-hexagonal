package com.ecommerce.application.catalog;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.catalog.ProductRepository;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;

/** Activates or deactivates a product. Asking for the current state changes and records nothing. */
public class ChangeProductStatusHandler {

    private final ProductRepository products;
    private final AuditLog auditLog;
    private final Clock clock;

    public ChangeProductStatusHandler(ProductRepository products, AuditLog auditLog, Clock clock) {
        this.products = products;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @Transactional
    public ProductResult handle(ChangeProductStatusCommand command) {
        var product = products.findById(command.productId())
                .orElseThrow(() -> new ProductNotFoundException(command.productId()));
        if (product.isActive() == command.active()) {
            return ProductResult.from(product);
        }
        if (command.active()) {
            product.activate();
        } else {
            product.deactivate();
        }
        products.save(product);
        var action = command.active() ? AuditAction.PRODUCT_ACTIVATED : AuditAction.PRODUCT_DEACTIVATED;
        auditLog.record(AuditEntry.of(clock.instant(), command.requestedBy(), action, AuditTarget.product(product.id())));
        return ProductResult.from(product);
    }
}
