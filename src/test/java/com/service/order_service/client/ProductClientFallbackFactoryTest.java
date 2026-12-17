package com.service.order_service.client;


import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;

import com.service.order_service.dto.StockRequest;
import com.service.order_service.exception.ProductServiceUnavailableException;

import feign.FeignException;

class ProductClientFallbackFactoryTest {

    private final ProductClientFallbackFactory factory = new ProductClientFallbackFactory();

    @Test
    void notFoundIsPassedThrough() {
        FeignException.NotFound notFound = mock(FeignException.NotFound.class);

        assertThatThrownBy(() -> factory.create(notFound).getProduct(1L))
                .isSameAs(notFound);
    }

    @Test
    void conflictIsPassedThrough() {
        FeignException.Conflict conflict = mock(FeignException.Conflict.class);

        assertThatThrownBy(() -> factory.create(conflict).reduceStock(1L, new StockRequest(1)))
                .isSameAs(conflict);
    }

    @Test
    void runtimeFailureBecomesUnavailable() {
        RuntimeException boom = new RuntimeException("connection refused");

        assertThatThrownBy(() -> factory.create(boom).getProduct(1L))
                .isInstanceOf(ProductServiceUnavailableException.class)
                .hasCause(boom);
    }

    @Test
    void timeoutBecomesUnavailable() {
        TimeoutException timeout = new TimeoutException("too slow");

        assertThatThrownBy(() -> factory.create(timeout).restoreStock(1L, new StockRequest(1)))
                .isInstanceOf(ProductServiceUnavailableException.class)
                .hasCause(timeout);
    }
}
