package com.service.order_service.event;


import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;
import com.service.order_service.entity.Order;
import com.service.order_service.entity.OutboxEvent;
import com.service.order_service.repository.OutboxEventRepository;


@Component
public class OrderEventPublisher {
	
	public static final String TOPIC="order-events";
	
	private final OutboxEventRepository outbox;
	private final JsonMapper mapper=JsonMapper.builder().build();
	
	public OrderEventPublisher(OutboxEventRepository outbox) {
		this.outbox=outbox;
	}
	
	/**Must run inside the order's trahsaction: the event row is saved or ralled back together with the order.*/
	@Transactional(propagation=Propagation.MANDATORY)
	public void publishOrderCreated(Order order) {
		List<OrderCreatedEvent.Item>items = order.getItems().stream().map(i->new OrderCreatedEvent.Item(i.getProductId(), i.getQuantity(),i.getUnitPrice())).toList();
		OrderCreatedEvent event=new OrderCreatedEvent(order.getId(), order.getUserEmail(), order.getTotalAmount(), order.getCreatedAt(), items);
		
		outbox.save(new OutboxEvent(TOPIC, String.valueOf(order.getId()), mapper.writeValueAsString(event)));
		
	}
	
}