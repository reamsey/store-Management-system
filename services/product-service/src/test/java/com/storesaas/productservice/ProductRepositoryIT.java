package com.storesaas.productservice;

import com.storesaas.platform.common.context.TenantContext;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductRepositoryIT extends AbstractIntegrationTest {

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

    @Autowired
    private TransactionTemplate transactionTemplate;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void appliesFlywayMigrationsAndIsolatesCatalogByBusinessId() {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        UUID biz1ProductId = transactionTemplate.execute(status -> {
            try (var _ = TenantContext.openScope("biz-pg-1")) {
                Category root = new Category();
                root.setName("Beverages");
                root.setSlug("beverages");
                root = categoryRepository.saveAndFlush(root);

                Category child = new Category();
                child.setName("Coffee");
                child.setSlug("coffee");
                child.setParentId(root.getId());
                child = categoryRepository.saveAndFlush(child);

                Brand brand = new Brand();
                brand.setName("Angkor Roast");
                brand.setLogoMediaId(UUID.randomUUID());
                brand = brandRepository.saveAndFlush(brand);

                Product product = new Product();
                product.setName("Espresso Beans");
                product.setCategoryId(child.getId());
                product.setBrandId(brand.getId());
                product.setUnitId(UUID.randomUUID());
                product.setProductTypeId(UUID.randomUUID());
                product.setPrimaryImageMediaId(UUID.randomUUID());
                product.setImageMediaIds(List.of(UUID.randomUUID(), UUID.randomUUID()));
                product = productRepository.saveAndFlush(product);

                ProductVariant variant = new ProductVariant();
                variant.setProductId(product.getId());
                variant.setSku("ESP-250G");
                variant.setName("250g Bag");
                variant = variantRepository.saveAndFlush(variant);

                Barcode barcode = new Barcode();
                barcode.setVariantId(variant.getId());
                barcode.setCode("8841234567890");
                barcode.setFormat(BarcodeFormat.EAN13);
                barcode.setPrimaryBarcode(true);
                barcodeRepository.saveAndFlush(barcode);

                Price price = new Price();
                price.setVariantId(variant.getId());
                price.setSellingPrice(new BigDecimal("12.5000"));
                price.setCostPrice(new BigDecimal("7.2500"));
                price.setCurrency("USD");
                priceRepository.saveAndFlush(price);

                return product.getId();
            }
        });

        // Duplicate barcode within same business is rejected by DB unique constraint
        assertThatThrownBy(() -> transactionTemplate.execute(status -> {
            try (var _ = TenantContext.openScope("biz-pg-1")) {
                Product p = productRepository.findById(biz1ProductId).orElseThrow();
                ProductVariant v2 = new ProductVariant();
                v2.setProductId(p.getId());
                v2.setSku("ESP-500G");
                v2.setName("500g Bag");
                v2 = variantRepository.saveAndFlush(v2);

                Barcode dup = new Barcode();
                dup.setVariantId(v2.getId());
                dup.setCode("8841234567890");
                dup.setFormat(BarcodeFormat.EAN13);
                barcodeRepository.saveAndFlush(dup);
                return null;
            }
        })).isInstanceOf(DataIntegrityViolationException.class);

        // Another business can reuse the same barcode and cannot see biz-pg-1 products
        transactionTemplate.execute(status -> {
            try (var _ = TenantContext.openScope("biz-pg-2")) {
                assertThat(productRepository.findAll()).isEmpty();
                assertThat(productRepository.findById(biz1ProductId)).isEmpty();
                assertThat(productRepository.existsById(biz1ProductId)).isFalse();

                Category cat2 = new Category();
                cat2.setName("Tea");
                cat2.setSlug("tea");
                cat2 = categoryRepository.saveAndFlush(cat2);

                Product p2 = new Product();
                p2.setName("Green Tea");
                p2.setCategoryId(cat2.getId());
                p2 = productRepository.saveAndFlush(p2);

                ProductVariant v2 = new ProductVariant();
                v2.setProductId(p2.getId());
                v2.setSku("TEA-100G");
                v2.setName("100g Tin");
                v2 = variantRepository.saveAndFlush(v2);

                Barcode b2 = new Barcode();
                b2.setVariantId(v2.getId());
                b2.setCode("8841234567890");
                b2.setFormat(BarcodeFormat.EAN13);
                barcodeRepository.saveAndFlush(b2);

                entityManager.clear();
                Page<Product> searchByBarcode = productRepository.search(
                        false, "", false, "", false, "", true, "%8841234567890%",
                        null, null, PageRequest.of(0, 10));
                assertThat(searchByBarcode.getContent())
                        .extracting(Product::getName)
                        .containsExactly("Green Tea");
                return null;
            }
        });
    }
}
