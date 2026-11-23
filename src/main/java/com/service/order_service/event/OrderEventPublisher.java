package com.service.order_service.event;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.service.order_service.entity.Order;


@Component
public class OrderEventPublisher {
	private static final Logger log=LoggerFactory.getLogger(OrderEventPublisher.class);
	public static final String TOPIC="order-events";
	
	private final KafkaTemplate<String, Object> kafkaTemplate;

	public OrderEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {

		this.kafkaTemplate = kafkaTemplate;
	}
	public void publishOrderCreated(Order order) {
	try {
		List<OrderCreatedEvent.Item>items=order.getItems().stream().map(i -> new OrderCreatedEvent.Item(i.getProductId(), i.getQuantity(), i.getUnitPrice())).toList();
		OrderCreatedEvent event=new OrderCreatedEvent(order.getId(), order.getUserEmail(), order.getTotalAmount(), order.getCreatedAt(), items);
		
		kafkaTemplate.send(TOPIC, String.valueOf(order.getId()), event).whenComplete((result, ex)->{
			if(ex!=null) {
				log.error("Failed to publish OrderCreated for order{}", order.getId(),ex);
			}else {
				log.info("Published OrderCreated for order{} to{}", order.getId(),TOPIC);
				
			}
		});
		
	}catch(Exception e) {
		log.error("Could  not publish OrderCreated for order{}", order.getId(), e);
		
	}
	
	}
}