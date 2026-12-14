package com.ecommerce.http.reporting;

import com.ecommerce.application.reporting.ActiveProductResult;
import com.ecommerce.application.reporting.ActiveProductsReportHandler;
import com.ecommerce.application.reporting.ListActiveProductsQuery;
import com.ecommerce.application.reporting.TopCustomerResult;
import com.ecommerce.application.reporting.TopCustomersHandler;
import com.ecommerce.application.reporting.TopSellingProductResult;
import com.ecommerce.application.reporting.TopSellingProductsHandler;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The three reports, only for {@code ADMIN} (see the security chain). */
@RestController
@RequestMapping("/api/reports")
class ReportController {

    private final ActiveProductsReportHandler activeProducts;
    private final TopSellingProductsHandler topSellingProducts;
    private final TopCustomersHandler topCustomers;

    ReportController(ActiveProductsReportHandler activeProducts, TopSellingProductsHandler topSellingProducts,
                     TopCustomersHandler topCustomers) {
        this.activeProducts = activeProducts;
        this.topSellingProducts = topSellingProducts;
        this.topCustomers = topCustomers;
    }

    @GetMapping("/active-products")
    Page<ActiveProductResult> activeProducts(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return activeProducts.handle(new ListActiveProductsQuery(new PageRequest(page, size)));
    }

    @GetMapping("/top-selling-products")
    List<TopSellingProductResult> topSellingProducts() {
        return topSellingProducts.handle();
    }

    @GetMapping("/top-customers")
    List<TopCustomerResult> topCustomers() {
        return topCustomers.handle();
    }
}
