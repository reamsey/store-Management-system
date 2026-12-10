package com.storesaas.productservice;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import com.storesaas.productservice.brand.domain.Brand;
import com.storesaas.productservice.brand.domain.BrandRepository;
import com.storesaas.productservice.category.domain.Category;
import com.storesaas.productservice.category.domain.CategoryRepository;
import com.storesaas.productservice.product.domain.Barcode;
import com.storesaas.productservice.product.domain.BarcodeFormat;
import com.storesaas.productservice.product.domain.BarcodeRepository;
import com.storesaas.productservice.product.domain.Price;
import com.storesaas.productservice.product.domain.PriceRepository;
import com.storesaas.productservice.product.domain.Product;
import com.storesaas.productservice.product.domain.ProductRepository;
import com.storesaas.productservice.product.domain.ProductVariant;
import com.storesaas.productservice.product.domain.ProductVariantRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:product_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cache.type=simple",
        "spring.cloud.config.enabled=false"
})
class ProductDomainRepositoryTest {

    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private BrandRepository brandRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private ProductVariantRepository variantRepository;
    @Autowired
    private BarcodeRepository barcodeRepository;
    @Autowired
    private PriceRepository priceRepository;
    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void persistsTenantScopedCatalogAndSearchesByNameSkuBarcodeAndCategory() {
        UUID categoryId;
        UUID productId;
        try (var _ = TenantContext.openScope("biz-h2-1")) {
            Category parent = new Category();
            parent.setName("Drinks");
            parent.setSlug("drinks");
            parent = categoryRepository.saveAndFlush(parent);

            Category child = new Category();
            child.setName("Hot Drinks");
            child.setSlug("hot-drinks");
            child.setParentId(parent.getId());
            child = categoryRepository.saveAndFlush(child);
            categoryId = child.getId();

            Brand brand = new Brand();
            brand.setName("Mekong");
            brand = brandRepository.saveAndFlush(brand);

            Product product = new Product();
            product.setName("Matcha Latte");
            product.setCategoryId(categoryId);
            product.setBrandId(brand.getId());
            product.setUnitId(UUID.randomUUID());
            product.setProductTypeId(UUID.randomUUID());
            product.setPrimaryImageMediaId(UUID.randomUUID());
            product.setImageMediaIds(List.of(UUID.randomUUID()));
            product = productRepository.saveAndFlush(product);
            productId = product.getId();

            ProductVariant variant = new ProductVariant();
            variant.setProductId(product.getId());
            variant.setSku("MATCHA-LG");
            variant.setName("Large");
            variant = variantRepository.saveAndFlush(variant);

            Barcode barcode = new Barcode();
            barcode.setVariantId(variant.getId());
            barcode.setCode("8840000111222");
            barcode.setFormat(BarcodeFormat.EAN13);
            barcode.setPrimaryBarcode(true);
            barcodeRepository.saveAndFlush(barcode);

            Price price = new Price();
            price.setVariantId(variant.getId());
            price.setSellingPrice(new BigDecimal("3.50"));
            price.setCostPrice(new BigDecimal("1.40"));
            price.setCurrency("USD");
            priceRepository.saveAndFlush(price);
        }

        try (var _ = TenantContext.openScope("biz-h2-2")) {
            Category other = new Category();
            other.setName("Snacks");
            other.setSlug("snacks");
            other = categoryRepository.saveAndFlush(other);

            Product otherProduct = new Product();
            otherProduct.setName("Rice Chips");
            otherProduct.setCategoryId(other.getId());
            productRepository.saveAndFlush(otherProduct);

            entityManager.clear();
            assertThat(productRepository.findById(productId)).isEmpty();
            assertThat(productRepository.existsById(productId)).isFalse();
            assertThat(categoryRepository.findById(categoryId)).isEmpty();
            assertThat(categoryRepository.existsById(categoryId)).isFalse();
        }

        entityManager.clear();

        try (var _ = TenantContext.openScope("biz-h2-1")) {
            assertThat(productRepository.findById(productId)).isPresent();
            Page<Product> bySku = productRepository.search(
                    false, "", false, "", true, "%matcha-lg%", false, "",
                    categoryId, true, PageRequest.of(0, 10));
            assertThat(bySku.getContent()).extracting(Product::getName).containsExactly("Matcha Latte");

            Page<Product> byBarcode = productRepository.search(
                    false, "", false, "", false, "", true, "%8840000111222%",
                    null, null, PageRequest.of(0, 10));
            assertThat(byBarcode.getContent()).extracting(Product::getName).containsExactly("Matcha Latte");
            assertThat(barcodeRepository.findByCodeIgnoreCase("8840000111222")).isPresent();
        }
    }
}
