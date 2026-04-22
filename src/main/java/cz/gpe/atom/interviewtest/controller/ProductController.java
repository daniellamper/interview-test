package cz.gpe.atom.interviewtest.controller;

import cz.gpe.atom.interviewtest.model.Product;
import cz.gpe.atom.interviewtest.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProduct(@PathVariable String id) {
        var product = productService.getProduct(id);
        return ResponseEntity.ok(product);
    }

    @PostMapping
    public ResponseEntity<Product> createProduct(@RequestBody Product product) {
        var created = productService.createProduct(product);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(
            @PathVariable String id,
            @RequestBody Product product) {
        var updated = productService.updateProduct(id, product);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{id}/reserve")
    public ResponseEntity<String> reserveStock(
            @PathVariable String id,
            @RequestParam int quantity) {

        var success = productService.reserveStock(id, quantity);

        if (success) {
            return ResponseEntity.ok("Stock reserved successfully");
        }
        return ResponseEntity.ok("Insufficient stock");
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        return ResponseEntity.ok(productService.getInventoryStats());
    }

    @PostMapping("/bulk-discount")
    public ResponseEntity<String> applyDiscount(
            @RequestParam String category,
            @RequestParam double discountPercent) {

        productService.applyBulkDiscount(category, discountPercent);

        return ResponseEntity.ok("Discount applied");
    }
}
