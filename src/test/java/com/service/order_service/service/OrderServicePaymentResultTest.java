package com.service.order_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.service.order_service.client.ProductClient;
import com.service.order_service.dto.StockRequest;
import com.service.order_service.entity.Order;
import com.service.order_service.entity.OrderItem;
import com.service.order_service.entity.OrderStatus;
import com.service.order_service.event.OrderEventPublisher;
import com.service.order_service.event.PaymentResultEvent;
import com.service.order_service.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServicePaymentResultTest {

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private ProductClient productClient;
	@Mock
	private OrderEventPublisher orderEventPublisher;
	@InjectMocks
	private OrderService orderService;

	private Order orderWithItem(OrderStatus status) {
		Order order = new Order();
		order.setUserEmail("user@test.com");
		order.setStatus(status);
		order.setTotalAmount(new BigDecimal("200.00"));
		order.setCreatedAt(Instant.now());
		OrderItem item = new OrderItem();
		item.setProductId(19L);
		item.setProductName("Phone");
		item.setUnitPrice(new BigDecimal("100.00"));
		item.setQuantity(2);
		order.addItem(item);
		return order;
	}

	// 1. payment completed -> a PENDING order becomes CONFIRMED
	@Test
	void completedPayment_confirmsPendingOrder() {
		Order order = orderWithItem(OrderStatus.PENDING);
		PaymentResultEvent event = mock(PaymentResultEvent.class);
		when(event.orderId()).thenReturn(1L);
		when(event.status()).thenReturn("COMPLETED");
		when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

		orderService.handlePaymentResult(event);

		assertEquals(OrderStatus.CONFIRMED, order.getStatus());
		verify(orderRepository).save(order);
		verifyNoInteractions(productClient); // stock stays reduced
	}

	// 2. payment failed -> the order is CANCELLED and the stock is restored
	@Test
	void failedPayment_cancelsOrderAndRestoresStock() {
		Order order = orderWithItem(OrderStatus.PENDING);
		PaymentResultEvent event = mock(PaymentResultEvent.class);
		when(event.orderId()).thenReturn(2L);
		when(event.status()).thenReturn("FAILED");
		when(orderRepository.findById(2L)).thenReturn(Optional.of(order));

		orderService.handlePaymentResult(event);

		assertEquals(OrderStatus.CANCELLED, order.getStatus());
		verify(productClient).restoreStock(eq(19L), any(StockRequest.class));
		verify(orderRepository).save(order);
	}

	// 3. unknown order id -> ignored
	@Test
	void unknownOrder_isIgnored() {
		PaymentResultEvent event = mock(PaymentResultEvent.class);
		when(event.orderId()).thenReturn(99L);
		when(orderRepository.findById(99L)).thenReturn(Optional.empty());

		orderService.handlePaymentResult(event);

		verify(orderRepository, never()).save(any(Order.class));
		verifyNoInteractions(productClient);
	}

	// 4. duplicate COMPLETED message for an already CONFIRMED order -> ignored (idempotent)
	@Test
	void duplicateCompletedEvent_isIgnored() {
		Order order = orderWithItem(OrderStatus.CONFIRMED);
		PaymentResultEvent event = mock(PaymentResultEvent.class);
		when(event.orderId()).thenReturn(3L);
		when(orderRepository.findById(3L)).thenReturn(Optional.of(order));

		orderService.handlePaymentResult(event);

		assertEquals(OrderStatus.CONFIRMED, order.getStatus());
		verify(orderRepository, never()).save(any(Order.class));
		verifyNoInteractions(productClient);
	}

	// 5. late FAILED message for an already CANCELLED order -> stock is NOT restored twice
	@Test
	void failedEventForCancelledOrder_doesNotRestoreStockAgain() {
		Order order = orderWithItem(OrderStatus.CANCELLED);
		PaymentResultEvent event = mock(PaymentResultEvent.class);
		when(event.orderId()).thenReturn(4L);
		when(orderRepository.findById(4L)).thenReturn(Optional.of(order));

		orderService.handlePaymentResult(event);

		assertEquals(OrderStatus.CANCELLED, order.getStatus());
		verifyNoInteractions(productClient);
		verify(orderRepository, never()).save(any(Order.class));
	}
}