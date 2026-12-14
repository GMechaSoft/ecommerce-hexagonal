package com.ecommerce.persistence.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class AuditEntryMapperTest {

    @Test
    void writesNoJsonForNoDetails() {
        assertThat(AuditEntryMapper.toJson(Map.of())).isNull();
    }

    @Test
    void writesAFlatObjectInKeyOrder() {
        var details = new TreeMap<>(Map.of("role", "ADMIN", "email", "ana@example.com"));

        assertThat(AuditEntryMapper.toJson(details)).isEqualTo("{\"email\":\"ana@example.com\",\"role\":\"ADMIN\"}");
    }

    @Test
    void escapesQuotesBackslashesAndControlCharacters() {
        var json = AuditEntryMapper.toJson(Map.of("email", "a\"b\\c\nd\u0001"));

        assertThat(json).isEqualTo("{\"email\":\"a\\\"b\\\\c\\nd\\u0001\"}");
    }
}
