package com.ecommerce.application.support;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockReader;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.inventory.StockSummary;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Quantity;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Fake of both inventory ports. Product data is made up: the handlers under test only pass it on. */
public final class InMemoryStock implements StockRepository, StockReader {

    private final Map<ProductId, Integer> units = new LinkedHashMap<>();

    public int units(ProductId productId) {
        var current = units.get(productId);
        if (current == null) {
            throw new IllegalStateException("No stock registered for product " + productId);
        }
        return current;
    }

    @Override
    public void register(ProductId productId, StockLevel initial) {
        units.put(productId, initial.units());
    }

    @Override
    public boolean increase(ProductId productId, Quantity quantity) {
        var current = units.get(productId);
        if (current == null || current > StockLevel.MAX_UNITS - quantity.units()) {
            return false;
        }
        units.put(productId, current + quantity.units());
        return true;
    }

    @Override
    public boolean decrease(ProductId productId, Quantity quantity) {
        var left = units(productId) - quantity.units();
        if (left < 0) {
            return false;
        }
        units.put(productId, left);
        return true;
    }

    @Override
    public Optional<StockSummary> findByProductId(ProductId productId) {
        return Optional.ofNullable(units.get(productId)).map(current -> summary(productId, current));
    }

    @Override
    public Page<StockSummary> list(PageRequest pageRequest) {
        var items = units.entrySet().stream()
                .skip(pageRequest.offset())
                .limit(pageRequest.size())
                .map(entry -> summary(entry.getKey(), entry.getValue()))
                .toList();
        return Page.of(items, pageRequest, units.size());
    }

    private static StockSummary summary(ProductId productId, int current) {
        return new StockSummary(productId, new Sku("SKU-1"), "Product", true, new StockLevel(current));
    }
}
