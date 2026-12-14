package com.ecommerce.persistence.reporting;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.reporting.ActiveProduct;
import com.ecommerce.domain.reporting.SalesReportReader;
import com.ecommerce.domain.reporting.TopCustomer;
import com.ecommerce.domain.reporting.TopSellingProduct;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.persistence.reporting.ReportRows.ActiveProductRow;
import com.ecommerce.persistence.reporting.ReportRows.TopCustomerRow;
import com.ecommerce.persistence.reporting.ReportRows.TopSellingProductRow;
import jakarta.persistence.EntityManager;
import java.util.List;

/**
 * {@link SalesReportReader} with JPQL projections over the entities of other features (ADR
 * 0005): the database groups, sorts and limits, so no order is ever loaded into memory. Every
 * order ends with a unique column, so ties always come out the same.
 */
public class JpaSalesReportReader implements SalesReportReader {

    private static final String ACTIVE_PRODUCTS = """
            SELECT p.id, p.sku, p.name, p.category, p.price, i.stock
            FROM ProductEntity p JOIN InventoryItemEntity i ON i.productId = p.id
            WHERE p.active = true
            ORDER BY lower(p.name), p.id""";

    private static final String TOP_SELLING_PRODUCTS = """
            SELECT p.id, p.sku, p.name, p.active, sum(l.quantity), count(o), sum(l.quantity * l.unitPrice)
            FROM OrderEntity o JOIN o.lines l JOIN ProductEntity p ON p.id = l.productId
            GROUP BY p.id, p.sku, p.name, p.active
            ORDER BY sum(l.quantity) DESC, sum(l.quantity * l.unitPrice) DESC, p.sku""";

    private static final String TOP_CUSTOMERS = """
            SELECT u.id, u.email, u.fullName, count(o), sum(o.total)
            FROM OrderEntity o JOIN UserEntity u ON u.id = o.customerId
            GROUP BY u.id, u.email, u.fullName
            ORDER BY count(o) DESC, sum(o.total) DESC, u.email""";

    private final EntityManager entityManager;

    public JpaSalesReportReader(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Page<ActiveProduct> activeProducts(PageRequest pageRequest) {
        var rows = entityManager.createQuery(ACTIVE_PRODUCTS, ActiveProductRow.class)
                .setFirstResult(Math.toIntExact(pageRequest.offset()))
                .setMaxResults(pageRequest.size())
                .getResultList();
        var total = entityManager.createQuery("SELECT count(p) FROM ProductEntity p WHERE p.active = true", Long.class)
                .getSingleResult();
        return Page.of(rows.stream().map(JpaSalesReportReader::toActiveProduct).toList(), pageRequest, total);
    }

    @Override
    public List<TopSellingProduct> topSellingProducts(int limit) {
        return entityManager.createQuery(TOP_SELLING_PRODUCTS, TopSellingProductRow.class)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(row -> new TopSellingProduct(new ProductId(row.productId()), new Sku(row.sku()), row.name(),
                        row.active(), row.unitsSold(), row.orders(), row.revenue()))
                .toList();
    }

    @Override
    public List<TopCustomer> topCustomers(int limit) {
        return entityManager.createQuery(TOP_CUSTOMERS, TopCustomerRow.class)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(row -> new TopCustomer(new UserId(row.customerId()), new Email(row.email()), row.fullName(),
                        row.orders(), row.totalSpent()))
                .toList();
    }

    private static ActiveProduct toActiveProduct(ActiveProductRow row) {
        return new ActiveProduct(new ProductId(row.productId()), new Sku(row.sku()), row.name(), row.category(),
                new Money(row.price()), new StockLevel(row.stock()));
    }
}
