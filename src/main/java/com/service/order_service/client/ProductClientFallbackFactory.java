package com.service.order_service.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import com.service.order_service.dto.ProductResponse;
import com.service.order_service.dto.StockRequest;
import com.service.order_service.exception.ProductServiceUnavailableException;

import feign.FeignException;

@Component
public class ProductClientFallbackFactory implements FallbackFactory<ProductClient> {
	
	@Override
	public ProductClient create(Throwable cause) {
		return new ProductClient() {
			@Override
			public ProductResponse getProduct(Long id) {
				throw translate(cause);
			}
			
			@Override
			public ProductResponse reduceStock(Long id, StockRequest request) {
				throw translate(cause);	
			}
			@Override
			public ProductResponse restoreStock(Long id, StockRequest request) {
				throw translate(cause);
			}
			
		};
	
		}

     private static RuntimeException translate(Throwable cause) {
    	 if(cause  instanceof FeignException.FeignClientException e) {
    		 return e;
    	 }
    	 return new ProductServiceUnavailableException("Product service is unavailable", cause);
    	 
     }
}
