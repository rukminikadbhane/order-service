package com.service.order_service.event;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.service.order_service.service.OrderService;
import com.service.order_service.event.PaymentResultEvent;

@Component
public class PaymentEventListener {
	private final OrderService  orderService;

		public PaymentEventListener(OrderService orderService) {
			super();
			this.orderService = orderService;
		}
		@KafkaListener(topics="payment-events", groupId="order-service")
		public void onPaymentResult(PaymentResultEvent event) {
			orderService.handlePaymentResult(event);
		}
		


	}


	

