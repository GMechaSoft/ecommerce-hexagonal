package com.ecommerce.http.catalog;

import com.ecommerce.application.catalog.ChangeProductStatusCommand;
import com.ecommerce.application.catalog.ChangeProductStatusHandler;
import com.ecommerce.application.catalog.CreateProductCommand;
import com.ecommerce.application.catalog.CreateProductHandler;
import com.ecommerce.application.catalog.GetProductHandler;
import com.ecommerce.application.catalog.GetProductQuery;
import com.ecommerce.application.catalog.ProductResult;
import com.ecommerce.application.catalog.SearchProductsHandler;
import com.ecommerce.application.catalog.SearchProductsQuery;
import com.ecommerce.application.catalog.UpdateProductCommand;
import com.ecommerce.application.catalog.UpdateProductHandler;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.ProductSearchCriteria;
import com.ecommerce.domain.catalog.ProductSort;
import com.ecommerce.domain.catalog.ProductStatus;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.http.shared.AuthenticatedUser;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Products. Reading is public and shows only active products, except to administrators; the
 * security chain keeps every change for {@code ADMIN}.
 */
@RestController
@RequestMapping("/api/products")
class ProductController {

    private final SearchProductsHandler searchProducts;
    private final GetProductHandler getProduct;
    private final CreateProductHandler createProduct;
    private final UpdateProductHandler updateProduct;
    private final ChangeProductStatusHandler changeProductStatus;

    ProductController(SearchProductsHandler searchProducts, GetProductHandler getProduct,
                      CreateProductHandler createProduct, UpdateProductHandler updateProduct,
                      ChangeProductStatusHandler changeProductStatus) {
        this.searchProducts = searchProducts;
        this.getProduct = getProduct;
        this.createProduct = createProduct;
        this.updateProduct = updateProduct;
        this.changeProductStatus = changeProductStatus;
    }

    /**
     * Every filter is optional. {@code status} only matters to administrators: everybody else
     * gets active products whatever they ask for.
     */
    @GetMapping
    Page<ProductResult> search(@RequestParam(required = false) @Nullable String q,
                               @RequestParam(required = false) @Nullable String category,
                               @RequestParam(required = false) @Nullable BigDecimal minPrice,
                               @RequestParam(required = false) @Nullable BigDecimal maxPrice,
                               @RequestParam(defaultValue = "ACTIVE") ProductStatus status,
                               @RequestParam(defaultValue = "NAME") ProductSort sort,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size,
                               @Nullable Authentication authentication) {
        var criteria = new ProductSearchCriteria(q, category, money(minPrice), money(maxPrice), status, sort);
        return searchProducts.handle(new SearchProductsQuery(criteria, new PageRequest(page, size),
                AuthenticatedUser.isAdmin(authentication)));
    }

    @GetMapping("/{id}")
    ProductResult get(@PathVariable UUID id, @Nullable Authentication authentication) {
        return getProduct.handle(new GetProductQuery(new ProductId(id), AuthenticatedUser.isAdmin(authentication)));
    }

    @PostMapping
    ResponseEntity<ProductResult> create(@Valid @RequestBody ProductRequest request, @AuthenticationPrincipal Jwt jwt) {
        var created = createProduct.handle(new CreateProductCommand(AuthenticatedUser.id(jwt), request.sku(),
                request.name(), request.description(), request.category(), request.price(),
                request.initialStock()));
        return ResponseEntity.created(URI.create("/api/products/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    ProductResult update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request,
                         @AuthenticationPrincipal Jwt jwt) {
        return updateProduct.handle(new UpdateProductCommand(AuthenticatedUser.id(jwt), new ProductId(id),
                request.name(), request.description(), request.category(), request.price()));
    }

    /** Activates or deactivates. */
    @PatchMapping("/{id}")
    ProductResult changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeProductStatusRequest request,
                               @AuthenticationPrincipal Jwt jwt) {
        return changeProductStatus.handle(new ChangeProductStatusCommand(AuthenticatedUser.id(jwt), new ProductId(id),
                request.active()));
    }

    /** The catalog's delete is a deactivation: orders and reports keep the product. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        changeProductStatus.handle(new ChangeProductStatusCommand(AuthenticatedUser.id(jwt), new ProductId(id), false));
    }

    private static @Nullable Money money(@Nullable BigDecimal amount) {
        return amount == null ? null : new Money(amount);
    }
}
