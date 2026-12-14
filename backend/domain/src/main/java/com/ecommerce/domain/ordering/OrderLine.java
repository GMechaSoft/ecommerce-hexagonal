package com.ecommerce.domain.ordering;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Preconditions;
import com.ecommerce.domain.shared.Quantity;
import java.math.BigDecimal;

/**
 * One product of an order, with the SKU, name and price it had when the order was placed.
 *
 * @param sku copied from the catalog, so the order reads on its own
 * @param productName copied from the catalog: renaming the product later never changes the order
 * @param unitPrice copied from the catalog: editing the product later never changes the order
 */
public record OrderLine(ProductId productId, Sku sku, String productName, Quantity quantity, Money unitPrice) {

    public static final int MAX_QUANTITY = 1_000;

    public OrderLine {
        Preconditions.requireValue(productId, "productId");
        Preconditions.requireValue(sku, "sku");
        productName = Preconditions.requireText(productName, "productName", Product.MAX_NAME_LENGTH);
        Preconditions.requireValue(quantity, "quantity");
        Preconditions.requireValue(unitPrice, "unitPrice");
        if (quantity.units() > MAX_QUANTITY) {
            throw new DomainValidationException("quantity must be at most " + MAX_QUANTITY + " per line");
        }
        if (!unitPrice.isPositive()) {
            throw new DomainValidationException("unitPrice must be greater than zero");
        }
    }

    /** Unbounded on purpose: {@link Order} checks the sum against {@link Money#MAX}. */
    BigDecimal amount() {
        return unitPrice.amount().multiply(BigDecimal.valueOf(quantity.units()));
    }

    public Money lineTotal() {
        return new Money(amount());
    }
}
