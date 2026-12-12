package com.service.order_service.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.TimeZone;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@DataJpaTest(properties="spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace=AutoConfigureTestDatabase.Replace.NONE)
public class OrderRepositoryIT {
	static {
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
	}
	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:16");
	
	@Autowired
	OrderRepository orderRepository;
	
	@Test
	void startsWithEmptyOrdersTable() {
		assertThat(orderRepository.count()).isZero();
	}
	

}
