package com.service.order_service.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.TimeZone;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.service.order_service.entity.IdempotencyRecord;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;

@Testcontainers
@DataJpaTest(properties="spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace=AutoConfigureTestDatabase.Replace.NONE)
public class IdempotencyConstraintTI {
	static {
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
		
	}
	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:16");
	 
	@Autowired
	EntityManager em;
	@Test
	void savesFirstRecordForUserAndKey() {
		em.persist(new IdempotencyRecord("a@test.com","key-1",1L));
		em.flush();
		
		Long count=em.createQuery("select count(r) from IdempotencyRecord r", Long.class).getSingleResult();
		assertThat(count).isEqualTo(1L);
	}
	@Test
	void rejectsSameKeyForSameUser() {
		em.persist(new IdempotencyRecord("a@test.com", "key-1", 2L));
		em.flush();
		
		assertThatThrownBy(()->{
			em.persist(new IdempotencyRecord("a@test.com", "key-1",2L));
			em.flush();
		}).isInstanceOf(PersistenceException.class);
		}
		@Test
	void allowsSameKeyForDifferentUser() {
		em.persist(new IdempotencyRecord("a@test.com", "key-1",1L));
		em.persist(new IdempotencyRecord("b@test.com","key-1",2L));
		
		Long count=em.createQuery("select count(r) from IdempotencyRecord r", Long.class).getSingleResult();
		assertThat(count).isEqualTo(2L);
	}
	
}
