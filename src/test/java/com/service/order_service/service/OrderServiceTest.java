package com.service.order_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.service.order_service.client.ProductClient;
import com.service.order_service.dto.CreateOrderRequest;
import com.service.order_service.dto.OrderItemRequest;
import com.service.order_service.dto.OrderResponse;
import com.service.order_service.dto.ProductResponse;
import com.service.order_service.dto.StockRequest;
import com.service.order_service.entity.Order;
import com.service.order_service.entity.OrderItem;
import com.service.order_service.entity.OrderStatus;
import com.service.order_service.event.OrderEventPublisher;
import com.service.order_service.exception.InsufficientStockException;
import com.service.order_service.exception.InvalidOrderStateException;
import com.service.order_service.exception.OrderNotFoundException;
import com.service.order_service.exception.ProductNotFoundException;
import com.service.order_service.repository.OrderRepository;

import feign.FeignException;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {
	@Mock
	private OrderRepository orderRepository;
	@Mock
	private ProductClient productClient;
	@Mock
	private OrderEventPublisher orderEventPublisher;
	@InjectMocks
	private OrderService orderService;
	
	private static final String EMAIL="user@test.com";
	
	private ProductResponse product(long id, String price, int stock) {
		return new ProductResponse(id,"Phone", new BigDecimal(price), stock);
		
	}
	private Order orderwithItem(OrderStatus status) {
		Order order=new Order();
		order.setUserEmail(EMAIL);
		order.setStatus(status);
		order.setTotalAmount(new BigDecimal("200.00"));
		order.setCreatedAt(java.time.Instant.now());
		OrderItem item=new OrderItem();
		item.setProductId(19l);
		item.setProductName("Phone");
		item.setUnitPrice(new BigDecimal("100.00"));
		item.setQuantity(2);
		order.addItem(item);
		return order;
	}
	//1.. create order succeeds
	@Test
	void createOrder_success_savesConfirmedOrderAndReducesStock() {
		when(productClient.getProduct(19L)).thenReturn(product(19L, "100.00",5));
		when(orderRepository.save(any(Order.class))).thenAnswer(inv ->inv.getArgument(0));
		
		
		CreateOrderRequest request=new CreateOrderRequest(List.of(new OrderItemRequest(19L,2)));
		OrderResponse response=orderService.createOrder(EMAIL, request);
		
		assertNotNull(response);
		ArgumentCaptor<Order>captor=ArgumentCaptor.forClass(Order.class);
		verify(orderRepository).save(captor.capture());
		Order saved=captor.getValue();
		assertEquals(OrderStatus.CONFIRMED, saved.getStatus());
		assertEquals(EMAIL, saved.getUserEmail());
		assertEquals(1, saved.getItems().size());
		assertEquals(0, new BigDecimal("200.00").compareTo(saved.getTotalAmount()));
		verify(productClient).reduceStock(eq(19L) , any(StockRequest.class));
		
	}
	//2.product does not exist
	@Test
	void createOrder_productNotFoundthrowsAndNothing() {
		when(productClient.getProduct(99L)).thenThrow(mock(FeignException.NotFound.class));
		
		CreateOrderRequest request=new CreateOrderRequest(List.of(new OrderItemRequest(99L,1)));
		
		assertThrows(ProductNotFoundException.class,() ->orderService.createOrder( EMAIL, request));
		verify(orderRepository, never()).save(any(Order.class));
		verify(productClient, never()).reduceStock(any(), any());
		
	}
	//3.not enough stock
	@Test
	void createOrder_insufficientStock_throwsAndSavesNothing() {
		when(productClient.getProduct(19L)).thenReturn(product(19L,"100.00",1));
		
		CreateOrderRequest request=new CreateOrderRequest(List.of(new OrderItemRequest(19L, 5)));
		
		
		assertThrows(InsufficientStockException.class, ()-> orderService.createOrder(EMAIL, request));
		verify(orderRepository, never()).save(any(Order.class));
		verify(productClient, never()).reduceStock(any(), any());
		
	}
	// 4.stock changed between check and reduce(409 from product-service)
	@Test
	void createOrder_stockConflictOnReduce_throwsInsufficientStock() {
	when(productClient.getProduct(19L)).thenReturn(product(19L,"100.00",5));
	when(productClient.reduceStock(eq(19L), any(StockRequest.class))).thenThrow(mock(FeignException.Conflict.class));
	
	CreateOrderRequest request=new CreateOrderRequest(List.of(new OrderItemRequest(19L,2)));
	
	assertThrows(InsufficientStockException.class, ()->orderService.createOrder(EMAIL, request));
	verify(orderRepository, never()).save(any(Order.class));
	
	}
	//5. cancel succeeds and restores stock
	@Test
	void cancelOrder_success_setsCancelledAndRestoreStock() {
		Order order= orderwithItem(OrderStatus.CONFIRMED);
		when(orderRepository.findByIdAndUserEmail(1L, EMAIL)).thenReturn(Optional.of(order));
		when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
		
		orderService.cancelOrder(1L, EMAIL);
		
		assertEquals(OrderStatus.CANCELLED, order.getStatus());
		verify(productClient).restoreStock(eq(19L), any(StockRequest.class));
		
		
		
	}
	//6. cancel an already cancelled order
	@Test
	void cancelOrder_alreadyCancelled_throwsAndDoesNotTouchStock() {
		Order order=orderwithItem(OrderStatus.CANCELLED);
		when(orderRepository.findByIdAndUserEmail(2L, EMAIL)).thenReturn(Optional.of(order));
		
		assertThrows(InvalidOrderStateException.class, () ->orderService.cancelOrder(2L, EMAIL));
		verifyNoInteractions(productClient);
	}
	//7 order belongs to another user(or does not exist
	@Test
	void cancelOrder_otherUsersOrder_throwsNotFound() {
		when(orderRepository.findByIdAndUserEmail(3L,"other@test.com")).thenReturn(Optional.empty());
		
		assertThrows(OrderNotFoundException.class, () -> orderService.cancelOrder(3L,"other@test.com"));
		verifyNoInteractions(productClient);
	}
}
