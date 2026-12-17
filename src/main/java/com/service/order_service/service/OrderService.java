package com.service.order_service.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import com.service.order_service.event.PaymentResultEvent;
import com.service.order_service.exception.InsufficientStockException;
import com.service.order_service.exception.InvalidOrderStateException;
import com.service.order_service.exception.OrderNotFoundException;
import com.service.order_service.exception.ProductNotFoundException;
import com.service.order_service.exception.ProductServiceUnavailableException;
import com.service.order_service.repository.OrderRepository;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;

@Service
public class OrderService {

	private final OrderRepository orderRepository;
	private final ProductClient productClient;
	private final OrderEventPublisher eventPublisher;

	// Retry only READ calls. Never retry reduceStock or restoreStock: a repeated write could change stock twice.
	private static final Retry PRODUCT_READ_RETRY = Retry.of("product-read", RetryConfig.custom()
			.maxAttempts(3)
			.waitDuration(Duration.ofMillis(300))
			.retryOnException(e -> e instanceof ProductServiceUnavailableException
					&& !(e.getCause() instanceof CallNotPermittedException))
			.build());

	public OrderService(OrderRepository orderRepository, ProductClient productClient,
			OrderEventPublisher eventPublisher) {
		this.orderRepository = orderRepository;
		this.productClient = productClient;
		this.eventPublisher = eventPublisher;
	}

	@Transactional
	public OrderResponse createOrder(String userEmail, CreateOrderRequest request) {
		List<ProductResponse> products = new ArrayList<>();
		for (OrderItemRequest item : request.items()) {
			ProductResponse product = fetchProduct(item.productId());
			if (product.stockQuantity() < item.quantity()) {
				throw new InsufficientStockException("Not enough stock for product " + item.productId()
						+ ": available " + product.stockQuantity() + ", requested " + item.quantity());
			}
			products.add(product);
		}
		Order order = new Order();
		order.setUserEmail(userEmail);
		order.setStatus(OrderStatus.PENDING);
		order.setCreatedAt(Instant.now());

		BigDecimal total = BigDecimal.ZERO;
		for (int i = 0; i < request.items().size(); i++) {
			OrderItemRequest itemReq = request.items().get(i);
			ProductResponse product = products.get(i);

			OrderItem item = new OrderItem();
			item.setProductId(product.id());
			item.setProductName(product.name());
			item.setUnitPrice(product.price());
			item.setQuantity(itemReq.quantity());
			order.addItem(item);

			total = total.add(product.price().multiply(BigDecimal.valueOf(itemReq.quantity())));
		}
		order.setTotalAmount(total);

		for (OrderItemRequest item : request.items()) {
			reduceStock(item.productId(), item.quantity());
		}
		Order saved = orderRepository.save(order);
		eventPublisher.publishOrderCreated(saved);
		return OrderResponse.from(saved);
	}

	private ProductResponse fetchProduct(Long productId) {
		try {
			return PRODUCT_READ_RETRY.executeSupplier(() -> productClient.getProduct(productId));
		} catch (FeignException.NotFound e) {
			throw new ProductNotFoundException("Product not found with id " + productId);
		}
	}

	private void reduceStock(Long productId, int quantity) {
		try {
			productClient.reduceStock(productId, new StockRequest(quantity));
		} catch (FeignException.NotFound e) {
			throw new ProductNotFoundException("Product not found with id " + productId);
		} catch (FeignException.Conflict e) {
			throw new InsufficientStockException("Not enough stock for product " + productId);
		}
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> getMyOrders(String userEmail) {
		return orderRepository.findByUserEmailOrderByCreatedAtDesc(userEmail)
				.stream().map(OrderResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public OrderResponse getMyOrder(Long id, String userEmail) {
		return OrderResponse.from(findMine(id, userEmail));
	}

	@Transactional
	public OrderResponse cancelOrder(Long id, String userEmail) {
		Order order = findMine(id, userEmail);
		if (order.getStatus() == OrderStatus.CANCELLED) {
			throw new InvalidOrderStateException("Order " + id + " is already cancelled");
		}
		for (OrderItem item : order.getItems()) {
			restoreStock(item.getProductId(), item.getQuantity());
		}
		order.setStatus(OrderStatus.CANCELLED);
		return OrderResponse.from(orderRepository.save(order));
	}

	private Order findMine(Long id, String userEmail) {
		return orderRepository.findByIdAndUserEmail(id, userEmail)
				.orElseThrow(() -> new OrderNotFoundException("Order not found with id " + id));
	}

	private void restoreStock(Long productId, int quantity) {
		try {
			productClient.restoreStock(productId, new StockRequest(quantity));
		} catch (FeignException.NotFound e) {
			// product was deleted: there is no stock to restore
		}
	}

	@Transactional
	public void handlePaymentResult(PaymentResultEvent event) {
		Order order = orderRepository.findById(event.orderId()).orElse(null);
		if (order == null || order.getStatus() != OrderStatus.PENDING) {
			return;
			// unknown order, or already handled or cancelled: ignore
		}
		if ("COMPLETED".equals(event.status())) {
			order.setStatus(OrderStatus.CONFIRMED);
		} else {
			for (OrderItem item : order.getItems()) {
				restoreStock(item.getProductId(), item.getQuantity());
			}
			order.setStatus(OrderStatus.CANCELLED);
		}
		orderRepository.save(order);
	}
}