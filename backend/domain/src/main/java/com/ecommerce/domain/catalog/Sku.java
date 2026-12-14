package com.ecommerce.domain.catalog;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Preconditions;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The business code of a product (stock keeping unit): 2 to 40 characters, upper-case letters,
 * digits and hyphens, starting with a letter or digit. Upper-cased, so {@code abc-1} and
 * {@code ABC-1} are the same product.
 */
public record Sku(String value) {

    public static final int MAX_LENGTH = 40;

    private static final Pattern SHAPE = Pattern.compile("^[A-Z0-9][A-Z0-9-]{1,39}$");

    public Sku {
        value = Preconditions.requireText(value, "sku", MAX_LENGTH).toUpperCase(Locale.ROOT);
        if (!SHAPE.matcher(value).matches()) {
            throw new DomainValidationException(
                    "sku must be 2 to 40 letters, digits or hyphens, starting with a letter or digit");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
