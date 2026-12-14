package com.ecommerce.persistence.catalog;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.ProductSearchCriteria;
import com.ecommerce.domain.catalog.ProductSearchReader;
import com.ecommerce.domain.catalog.ProductSort;
import com.ecommerce.domain.catalog.ProductSummary;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * {@link ProductSearchReader} with JPQL projections (ADR 0005): the database filters, sorts and
 * paginates. The query is built only from fixed fragments; every value the user sends travels
 * as a bound parameter, so the text cannot change the query.
 */
public class JpaProductSearchReader implements ProductSearchReader {

    private static final String SELECT = "SELECT p.id, p.sku, p.name, p.description, p.category, p.price, p.active,"
            + " p.createdAt FROM ProductEntity p";

    private final EntityManager entityManager;

    public JpaProductSearchReader(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Page<ProductSummary> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
        var filter = Filter.from(criteria);
        var rows = bind(entityManager.createQuery(SELECT + filter.where + orderBy(criteria.sort()), ProductRow.class),
                filter.parameters)
                .setFirstResult(Math.toIntExact(pageRequest.offset()))
                .setMaxResults(pageRequest.size())
                .getResultList();
        var total = bind(entityManager.createQuery("SELECT count(p) FROM ProductEntity p" + filter.where, Long.class),
                filter.parameters)
                .getSingleResult();
        return Page.of(rows.stream().map(JpaProductSearchReader::toSummary).toList(), pageRequest, total);
    }

    /** Every order ends with the id, so rows with equal values keep their place between pages. */
    private static String orderBy(ProductSort sort) {
        return switch (sort) {
            case NAME -> " ORDER BY lower(p.name), p.id";
            case PRICE_ASC -> " ORDER BY p.price, p.id";
            case PRICE_DESC -> " ORDER BY p.price DESC, p.id";
            case NEWEST -> " ORDER BY p.createdAt DESC, p.id";
        };
    }

    private static <T> TypedQuery<T> bind(TypedQuery<T> query, Map<String, Object> parameters) {
        parameters.forEach(query::setParameter);
        return query;
    }

    private static ProductSummary toSummary(ProductRow row) {
        return new ProductSummary(new ProductId(row.id()), new Sku(row.sku()), row.name(), row.description(),
                row.category(), new Money(row.price()), row.active(), row.createdAt());
    }

    /** The WHERE clause for the filters present, and the values to bind. */
    private record Filter(String where, Map<String, Object> parameters) {

        static Filter from(ProductSearchCriteria criteria) {
            var conditions = new ArrayList<String>();
            var parameters = new LinkedHashMap<String, Object>();
            var text = criteria.text();
            if (text != null) {
                conditions.add("(lower(p.sku) LIKE :text ESCAPE '\\' OR lower(p.name) LIKE :text ESCAPE '\\'"
                        + " OR lower(p.description) LIKE :text ESCAPE '\\')");
                parameters.put("text", "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%");
            }
            var category = criteria.category();
            if (category != null) {
                conditions.add("lower(p.category) = :category");
                parameters.put("category", category.toLowerCase(Locale.ROOT));
            }
            var minPrice = criteria.minPrice();
            if (minPrice != null) {
                conditions.add("p.price >= :minPrice");
                parameters.put("minPrice", minPrice.amount());
            }
            var maxPrice = criteria.maxPrice();
            if (maxPrice != null) {
                conditions.add("p.price <= :maxPrice");
                parameters.put("maxPrice", maxPrice.amount());
            }
            switch (criteria.status()) {
                case ACTIVE -> conditions.add("p.active = true");
                case INACTIVE -> conditions.add("p.active = false");
                case ANY -> { }
            }
            var where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
            return new Filter(where, parameters);
        }

        /** So that "%" or "_" typed by the user are searched literally, not as wildcards. */
        private static String escapeLike(String text) {
            return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        }
    }
}
