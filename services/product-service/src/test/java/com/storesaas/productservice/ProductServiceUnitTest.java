package com.storesaas.productservice;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.productservice.category.api.CategoryDtos.UpdateCategoryRequest;
import com.storesaas.productservice.category.application.CategoryMapper;
import com.storesaas.productservice.category.application.CategoryService;
import com.storesaas.productservice.category.domain.Category;
import com.storesaas.productservice.category.domain.CategoryRepository;
import com.storesaas.productservice.product.domain.Product;
import com.storesaas.productservice.product.domain.ProductErrorCode;
import com.storesaas.productservice.product.domain.ProductRepository;
import com.storesaas.productservice.product.infrastructure.ProductEventPayload;
import com.storesaas.productservice.product.infrastructure.ProductEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceUnitTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void detectsCategoryCyclesWhenUpdatingParent() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        CategoryMapper mapper = Mappers.getMapper(CategoryMapper.class);
        CategoryService service = new CategoryService(categoryRepository, productRepository, mapper);

        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();

        Category root = new Category();
        root.setId(rootId);
        root.setName("Root");
        root.setSlug("root");

        Category child = new Category();
        child.setId(childId);
        child.setName("Child");
        child.setSlug("child");
        child.setParentId(rootId);

        when(categoryRepository.findById(rootId)).thenReturn(Optional.of(root));
        when(categoryRepository.findById(childId)).thenReturn(Optional.of(child));
        when(categoryRepository.existsBySlugIgnoreCaseAndIdNot("root", rootId)).thenReturn(false);

        assertThatThrownBy(() -> service.update(
                rootId,
                new UpdateCategoryRequest("Root", "root", null, childId, true)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ProductErrorCode.CATEGORY_CYCLE_DETECTED));
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishesVersionedProductEventWithBusinessKey() {
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        ObjectProvider<KafkaEventPublisher> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(kafkaPublisher);

        ProductEventPublisher publisher = new ProductEventPublisher(provider, "product.events");
        Product product = new Product();
        product.setId(UUID.randomUUID());
        product.setBusinessId("biz-evt-1");
        product.setName("Jasmine Tea");
        product.setCategoryId(UUID.randomUUID());
        product.setActive(true);

        publisher.publishCreated(product);

        ArgumentCaptor<EventEnvelope<ProductEventPayload>> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(kafkaPublisher).publish(eq("product.events"), captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(ProductEventPublisher.EVENT_CREATED);
        assertThat(captor.getValue().version()).isEqualTo(1);
        assertThat(captor.getValue().businessId()).isEqualTo("biz-evt-1");
        assertThat(captor.getValue().payload().name()).isEqualTo("Jasmine Tea");
    }
}
