package com.service.order_service.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.exceptions.base.MockitoException;
import org.mockito.junit.jupiter.MockitoExtension;

import com.service.order_service.client.ProductClient;
import com.service.order_service.dto.CreateOrderRequest;
import com.service.order_service.dto.OrderItemRequest;
import com.service.order_service.event.OrderEventPublisher;
import com.service.order_service.exception.ProductNotFoundException;
import com.service.order_service.exception.ProductServiceUnavailableException;
import com.service.order_service.repository.OrderRepository;

import feign.FeignException;

@ExtendWith(MockitoExtension.class)
class OrderServiceRetryTest {
	
	@Mock
	OrderRepository orderRepository;
	@Mock
	ProductClient productClient;
	@Mock
	OrderEventPublisher eventPublisher;
	
	@InjectMocks
	OrderService orderService;
	
	private CreateOrderRequest oneItem() {
		return new CreateOrderRequest(List.of(new OrderItemRequest(19L,1)));
		
	}
	@Test
	void retriesThreeTimesThenGivesUp() {
		when(productClient.getProduct(19L))
		.thenThrow(new ProductServiceUnavailableException("down", new RuntimeException()));
		
		assertThatThrownBy(()->orderService.createOrder("a@test.com", oneItem()))
		.isInstanceOf(ProductServiceUnavailableException.class);
		
		verify(productClient, times(3)).getProduct(19L);
		
	}
	@Test
	void notFoundIsNotRetried() {
		when(productClient.getProduct(19L)).thenThrow(mock(FeignException.NotFound.class));
		
		
		assertThatThrownBy(()->orderService.createOrder("a@test.com", oneItem()))
		.isInstanceOf(ProductNotFoundException.class);
		
		
		verify(productClient, times(1)).getProduct(19L);
	}

	

}
