package com.ecommerce.domain.identity;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Preconditions;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * An email address, stripped and lower-cased so that two spellings of the same address are
 * equal. The check is deliberately loose (something@domain.tld): only a confirmation email
 * could prove the address exists.
 */
public record Email(String value) {

    public static final int MAX_LENGTH = 254;

    private static final Pattern SHAPE = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    public Email {
        value = Preconditions.requireText(value, "email", MAX_LENGTH).toLowerCase(Locale.ROOT);
        if (!SHAPE.matcher(value).matches()) {
            throw new DomainValidationException("email is not a valid address");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
