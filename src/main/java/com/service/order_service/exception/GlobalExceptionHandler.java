package com.service.order_service.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import feign.FeignException;

@RestControllerAdvice
public class GlobalExceptionHandler {
	@ExceptionHandler(ProductNotFoundException.class)
	public ProblemDetail handleProductNotFound(ProductNotFoundException ex) {
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Product not found");
		return pd;
	}
	@ExceptionHandler(InsufficientStockException.class)
	public ProblemDetail handleInsufficientStock(InsufficientStockException ex) {
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("Insufficient stock");
		return pd;
	}
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
		Map<String, String>errors=new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors().forEach(e->errors.put(e.getField(), e.getDefaultMessage()));
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
		pd.setTitle("Invalid request");
		pd.setProperty("errors", errors);
		return pd;
	}
	@ExceptionHandler(MissingRequestHeaderException.class)
	public ProblemDetail handleMissingHeader(MissingRequestHeaderException ex) {
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Missing header:"+ex.getHeaderName());
		pd.setTitle("Missing header");
		return pd;
	}
	@ExceptionHandler(OrderNotFoundException.class)
	public ProblemDetail handleOrderNotFound(OrderNotFoundException ex) {
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Order not found");
		return pd;
		
	}
	
	@ExceptionHandler(InvalidOrderStateException.class)
	public ProblemDetail handleInvalidState(InvalidOrderStateException ex) {
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("Invalid order state");
		return pd;
	}
	public ProblemDetail handleFeign(FeignException ex) {
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Product service is unavailable or returned an error. Please try again later.");
		pd.setTitle("Dependency failure");
		return pd;
	}
	@ExceptionHandler(ProductServiceUnavailableException.class)
	public ProblemDetail handleProductUnavailable(ProductServiceUnavailableException ex) {
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Product service is unavailable. Please try again later.");
		pd.setTitle("Dependency failure");
		return pd;
	}
	
	public ProblemDetail handlerFeign(FeignException ex) {
		ProblemDetail pd=ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Product service is unavailable or returned an error. Please try again later.");
		pd.setTitle("Dependency failure");
		return pd;
	}
	
	

}
