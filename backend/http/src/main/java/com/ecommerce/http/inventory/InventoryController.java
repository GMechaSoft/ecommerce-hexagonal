package com.ecommerce.http.inventory;

import com.ecommerce.application.inventory.AdjustStockCommand;
import com.ecommerce.application.inventory.AdjustStockHandler;
import com.ecommerce.application.inventory.GetStockHandler;
import com.ecommerce.application.inventory.GetStockQuery;
import com.ecommerce.application.inventory.ListStockHandler;
import com.ecommerce.application.inventory.ListStockQuery;
import com.ecommerce.application.inventory.StockResult;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.http.shared.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Stock of the products, only for {@code ADMIN} (see the security chain). */
@RestController
@RequestMapping("/api/inventory")
class InventoryController {

    private final ListStockHandler listStock;
    private final GetStockHandler getStock;
    private final AdjustStockHandler adjustStock;

    InventoryController(ListStockHandler listStock, GetStockHandler getStock, AdjustStockHandler adjustStock) {
        this.listStock = listStock;
        this.getStock = getStock;
        this.adjustStock = adjustStock;
    }

    @GetMapping
    Page<StockResult> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return listStock.handle(new ListStockQuery(new PageRequest(page, size)));
    }

    @GetMapping("/{productId}")
    StockResult get(@PathVariable UUID productId) {
        return getStock.handle(new GetStockQuery(new ProductId(productId)));
    }

    /** Stock is never overwritten: each change adds or removes units (ADR 0004). */
    @PostMapping("/{productId}/adjustments")
    StockResult adjust(@PathVariable UUID productId, @Valid @RequestBody AdjustStockRequest request,
                       @AuthenticationPrincipal Jwt jwt) {
        return adjustStock.handle(new AdjustStockCommand(AuthenticatedUser.id(jwt), new ProductId(productId),
                request.type(), request.quantity()));
    }
}
