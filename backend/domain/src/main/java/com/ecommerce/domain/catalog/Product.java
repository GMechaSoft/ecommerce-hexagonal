package com.ecommerce.domain.catalog;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Preconditions;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * A product for sale. Products are deactivated, never deleted: orders and reports keep
 * referring to them. The SKU is fixed at creation. Stock lives in inventory, not here.
 */
public final class Product {

    public static final int MAX_NAME_LENGTH = 150;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;
    public static final int MAX_CATEGORY_LENGTH = 60;

    private final ProductId id;
    private final Sku sku;
    private String name;
    private @Nullable String description;
    private String category;
    private Money price;
    private boolean active;
    private final Instant createdAt;

    private Product(ProductId id, Sku sku, String name, @Nullable String description, String category,
                    Money price, boolean active, Instant createdAt) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.category = category;
        this.price = price;
        this.active = active;
        this.createdAt = createdAt;
    }

    /** A new, active product. Normalizes and validates every value. */
    public static Product create(Sku sku, String name, @Nullable String description, String category,
                                 Money price, Instant now) {
        return new Product(
                ProductId.newId(),
                Preconditions.requireValue(sku, "sku"),
                normalizeName(name),
                normalizeDescription(description),
                normalizeCategory(category),
                requirePositive(price),
                true,
                Preconditions.requireValue(now, "createdAt"));
    }

    /** Rebuilds a stored product without validating it again; only mappers call this. */
    public static Product reconstitute(ProductId id, Sku sku, String name, @Nullable String description,
                                       String category, Money price, boolean active, Instant createdAt) {
        return new Product(id, sku, name, description, category, price, active, createdAt);
    }

    /** Replaces the editable data. Validates everything before changing anything. */
    public void update(String name, @Nullable String description, String category, Money price) {
        var newName = normalizeName(name);
        var newDescription = normalizeDescription(description);
        var newCategory = normalizeCategory(category);
        var newPrice = requirePositive(price);
        this.name = newName;
        this.description = newDescription;
        this.category = newCategory;
        this.price = newPrice;
    }

    public void activate() {
        active = true;
    }

    public void deactivate() {
        active = false;
    }

    private static String normalizeName(@Nullable String name) {
        return Preconditions.requireText(name, "name", MAX_NAME_LENGTH);
    }

    /** Optional: blank text means no description (ADR 0006). */
    private static @Nullable String normalizeDescription(@Nullable String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return Preconditions.requireText(description, "description", MAX_DESCRIPTION_LENGTH);
    }

    /** Inner runs of blanks become one space, so "Home  Office" and "Home Office" match. */
    static String normalizeCategory(@Nullable String category) {
        return Preconditions.requireText(category, "category", MAX_CATEGORY_LENGTH).replaceAll("\\s+", " ");
    }

    private static Money requirePositive(@Nullable Money price) {
        var value = Preconditions.requireValue(price, "price");
        if (!value.isPositive()) {
            throw new DomainValidationException("price must be greater than zero");
        }
        return value;
    }

    public ProductId id() {
        return id;
    }

    public Sku sku() {
        return sku;
    }

    public String name() {
        return name;
    }

    public @Nullable String description() {
        return description;
    }

    public String category() {
        return category;
    }

    public Money price() {
        return price;
    }

    public boolean isActive() {
        return active;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
