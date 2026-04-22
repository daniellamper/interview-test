package cz.gpe.atom.interviewtest.service;

import cz.gpe.atom.interviewtest.model.Product;
import cz.gpe.atom.interviewtest.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;

    private final Map<String, Product> productCache = new HashMap<>();

    private final AtomicInteger totalReserved = new AtomicInteger(0);

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Cacheable(value = "products", key = "#id")
    public Product getProduct(String id) {
        return productRepository.findById(id).orElse(null);
    }

    @CacheEvict(value = "products", key = "#product.id")
    public Product createProduct(Product product) {
        var existingProduct = productRepository.findBySku(product.getSku());
        if (existingProduct.isPresent()) {
            throw new RuntimeException("Product with SKU " + product.getSku() + " already exists");
        }

        product.setCreatedAt(LocalDateTime.now());
        product.setActive(true);

        var savedProduct = productRepository.save(product);

        productCache.put(savedProduct.getId(), savedProduct);
        log.info("Created product: {}", savedProduct.getId());

        return savedProduct;
    }

    @Transactional
    public Product updateProduct(String id, Product updatedFields) {
        var product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));

        if (updatedFields.getName() != null) {
            product.setName(updatedFields.getName());
        }
        if (updatedFields.getPrice() != null) {
            product.setPrice(updatedFields.getPrice());
        }
        if (updatedFields.getCategory() != null) {
            product.setCategory(updatedFields.getCategory());
        }

        if (updatedFields.getQuantity() != 0) {
            product.setQuantity(updatedFields.getQuantity());
        }

        product.setUpdatedAt(LocalDateTime.now());

        var savedProduct = productRepository.save(product);

        productCache.put(id, savedProduct);

        return savedProduct;
    }

    public boolean reserveStock(String productId, int requestedQuantity) {
        var product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return false;
        }

        if (product.getQuantity() >= requestedQuantity) {
            product.setQuantity(product.getQuantity() - requestedQuantity);
            productRepository.save(product);

            totalReserved.addAndGet(requestedQuantity);
            log.info("Reserved {} units of product {}", requestedQuantity, productId);
            return true;
        }

        return false;
    }

    public Map<String, Object> getInventoryStats() {
        var products = productRepository.findByActiveTrue();

        var stats = new HashMap<String, Object>();
        stats.put("totalProducts", products.size());
        stats.put("totalReserved", totalReserved.get());

        var totalValue = BigDecimal.ZERO;
        for (var product : products) {
            totalValue = totalValue.add(
                    product.getPrice().multiply(BigDecimal.valueOf(product.getQuantity()))
            );
        }
        stats.put("totalInventoryValue", totalValue);

        return stats;
    }

    public void deleteProduct(String id) {
        productRepository.deleteById(id);
        productCache.remove(id);
        log.info("Deleted product: {}", id);
    }

    public void applyBulkDiscount(String category, double discountPercent) {
        var products = productRepository.findByCategory(category);

        for (var product : products) {
            var discountFactor = 1.0 - (discountPercent / 100.0);
            var newPrice = product.getPrice().multiply(BigDecimal.valueOf(discountFactor));
            product.setPrice(newPrice);
            productRepository.save(product);
        }

        log.info("Applied {}% discount to {} products in category {}",
                discountPercent, products.size(), category);
    }
}
