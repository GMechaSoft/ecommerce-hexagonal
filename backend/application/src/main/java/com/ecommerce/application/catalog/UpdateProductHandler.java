package com.ecommerce.application.catalog;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.shared.Money;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;

public class UpdateProductHandler {

    private final ProductRepository products;
    private final AuditLog auditLog;
    private final Clock clock;

    public UpdateProductHandler(ProductRepository products, AuditLog auditLog, Clock clock) {
        this.products = products;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @Transactional
    public ProductResult handle(UpdateProductCommand command) {
        var product = products.findById(command.productId())
                .orElseThrow(() -> new ProductNotFoundException(command.productId()));
        product.update(command.name(), command.description(), command.category(), new Money(command.price()));
        products.save(product);
        auditLog.record(AuditEntry.of(clock.instant(), command.requestedBy(), AuditAction.PRODUCT_UPDATED,
                AuditTarget.product(product.id())));
        return ProductResult.from(product);
    }
}
