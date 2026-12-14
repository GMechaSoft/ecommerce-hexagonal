package com.ecommerce.http.shared;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.OrderId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * Writes the domain's value objects as plain text ({@code "id": "4f1c..."} rather than
 * {@code "id": {"value": "4f1c..."}}), without Jackson annotations in the domain (ADR 0003).
 */
@Configuration(proxyBeanMethods = false)
class JacksonConfiguration {

    @Bean
    JacksonModule valueObjectsModule() {
        return new SimpleModule("value-objects")
                .addSerializer(UserId.class, ToStringSerializer.instance)
                .addSerializer(ProductId.class, ToStringSerializer.instance)
                .addSerializer(OrderId.class, ToStringSerializer.instance);
    }
}
