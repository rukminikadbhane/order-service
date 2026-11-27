package com.service.order_service.event;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.service.order_service.entity.OutboxEvent;
import com.service.order_service.repository.OutboxEventRepository;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OutboxRelay {
	private static Logger log=LoggerFactory.getLogger(OutboxRelay.class);
	private final OutboxEventRepository outbox;
	private final KafkaTemplate<String,Object>kafkaTemplate;
	private final JsonMapper mapper=JsonMapper.builder().build();
	
	public OutboxRelay(OutboxEventRepository outbox, KafkaTemplate<String, Object> kafkaTemplate) {
		super();
		this.outbox = outbox;
		this.kafkaTemplate = kafkaTemplate;
	}
	@Scheduled(fixedDelay=2000)
	public void relay() {
		List<OutboxEvent>pending=outbox.findTop50BySentAtIsNullOrderByIdAsc();
		for(OutboxEvent e:pending) {
		try {
			OrderCreatedEvent event=mapper.readValue(e.getPayload(), OrderCreatedEvent.class);
			kafkaTemplate.send(e.getTopic(), e.getEventKey(), event).get(5, TimeUnit.SECONDS);
			e.markSent();
			outbox.save(e);
			log.info("Outbox:sent event {} to {}", e.getEventKey(), e.getTopic());
			
		}catch(Exception ex) {
			log.warn("Outbox:Kafka not reachable, will retry in 2 seconds({}) ",ex.getMessage());
			return;
		}
	}
	
	}	
	
	


}
