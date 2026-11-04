package com.service.order_service.service;

import java.math.BigDecimal;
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
import com.service.order_service.exception.InsufficientStockException;
import com.service.order_service.exception.ProductNotFoundException;
import com.service.order_service.repository.OrderRepository;

import feign.FeignException;

@Service
public class OrderService {

	private final OrderRepository orderRepository;
	private final ProductClient productClient;
	public OrderService(OrderRepository orderRepository, ProductClient productClient) {
		super();
		this.orderRepository = orderRepository;
		this.productClient = productClient;
	}
	@Transactional
	public OrderResponse createOrder(String userEmail, CreateOrderRequest request) {
		List<ProductResponse>products=new ArrayList<>();
		for(OrderItemRequest item :request.items()) {
			ProductResponse product=fetchProduct(item.productId());
			if(product.stockQuantity()<item.quantity()) {
				throw new InsufficientStockException("Not enough stock for product " + item.productId()
				+ ": available " + product.stockQuantity() + ", requested " + item.quantity());
			}
			products.add(product);
		}
		Order order=new Order();
		order.setUserEmail(userEmail);
		order.setStatus(OrderStatus.CONFIRMED);
		order.setCreatedAt(Instant.now());
		
		BigDecimal total=BigDecimal.ZERO;
		for(int i=0; i<request.items().size();i++) {
			OrderItemRequest itemReq=request.items().get(i);
			ProductResponse product=products.get(i);
			
			OrderItem item=new OrderItem();
			item.setProductId(product.id());
			item.setProductName(product.name());
			item.setUnitPrice(product.price());
			item.setQuantity(itemReq.quantity());
			order.addItem(item);
			
			total=total.add(product.price().multiply(BigDecimal.valueOf(itemReq.quantity())));
			
		}
		order.setTotalAmount(total);
		
		for(OrderItemRequest item : request.items()) {
			reduceStock(item.productId(), item.quantity());
		}
		return OrderResponse.from(orderRepository.save(order));
		
	}
	private ProductResponse fetchProduct(Long productId) {
		try {
			return productClient.getProduct(productId);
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
}
	
