package com.ecommerce.application.catalog;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.shared.Money;
import java.time.Clock;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

public class CreateProductHandler {

    private final ProductRepository products;
    private final StockRepository stock;
    private final AuditLog auditLog;
    private final Clock clock;

    public CreateProductHandler(ProductRepository products, StockRepository stock, AuditLog auditLog,
                                Clock clock) {
        this.products = products;
        this.stock = stock;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @Transactional
    public ProductResult handle(CreateProductCommand command) {
        var sku = new Sku(command.sku());
        // Checked first for a clear 409; the unique constraint still covers concurrent requests.
        if (products.existsBySku(sku)) {
            throw new SkuAlreadyExistsException(sku);
        }
        var initialStock = new StockLevel(command.initialStock());
        var now = clock.instant();
        var product = Product.create(sku, command.name(), command.description(), command.category(),
                new Money(command.price()), now);
        products.save(product);
        stock.register(product.id(), initialStock);
        auditLog.record(AuditEntry.of(now, command.requestedBy(), AuditAction.PRODUCT_CREATED,
                AuditTarget.product(product.id()), Map.of("sku", sku.value(), "initialStock", String.valueOf(initialStock.units()))));
        return ProductResult.from(product);
    }
}
