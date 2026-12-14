package com.ecommerce.domain.catalog;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Preconditions;
import org.jspecify.annotations.Nullable;

/**
 * What to search for. Every filter is optional ({@code null} means "any"); the filters that are
 * present must all match.
 *
 * @param text     contained in the SKU, the name or the description, ignoring case
 * @param category equal to the category, ignoring case
 * @param minPrice lowest price, inclusive
 * @param maxPrice highest price, inclusive
 */
public record ProductSearchCriteria(@Nullable String text, @Nullable String category, @Nullable Money minPrice,
                                    @Nullable Money maxPrice, ProductStatus status, ProductSort sort) {

    public static final int MAX_TEXT_LENGTH = 100;

    public ProductSearchCriteria {
        text = blankToNull(text);
        if (text != null) {
            text = Preconditions.requireText(text, "text", MAX_TEXT_LENGTH);
        }
        category = blankToNull(category);
        if (category != null) {
            category = Product.normalizeCategory(category);
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new DomainValidationException("minPrice must not be greater than maxPrice");
        }
        Preconditions.requireValue(status, "status");
        Preconditions.requireValue(sort, "sort");
    }

    /** The same search restricted to active products, for callers who may not see the rest. */
    public ProductSearchCriteria activeOnly() {
        return new ProductSearchCriteria(text, category, minPrice, maxPrice, ProductStatus.ACTIVE, sort);
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
