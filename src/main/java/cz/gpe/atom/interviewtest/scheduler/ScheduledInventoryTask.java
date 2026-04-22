package cz.gpe.atom.interviewtest.scheduler;

import cz.gpe.atom.interviewtest.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScheduledInventoryTask {

    private static final Logger log = LoggerFactory.getLogger(ScheduledInventoryTask.class);

    private final ProductRepository productRepository;

    private boolean maintenanceInProgress = false;

    public ScheduledInventoryTask(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Scheduled(fixedRate = 60000)
    public void cleanupInactiveProducts() {
        maintenanceInProgress = true;

        try {
            var inactiveProducts = productRepository.findAll().stream()
                    .filter(p -> !p.isActive())
                    .toList();

            for (var product : inactiveProducts) {
                productRepository.delete(product);
                log.info("Cleaned up inactive product: {}", product.getSku());
            }

        } catch (Exception e) {
            log.error("Cleanup failed");
        } finally {
            maintenanceInProgress = false;
        }
    }
}
