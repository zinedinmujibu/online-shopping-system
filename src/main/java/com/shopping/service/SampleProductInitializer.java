package com.shopping.service;

import java.math.BigDecimal;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.shopping.entity.Clothing;
import com.shopping.entity.Electronics;

@Configuration(proxyBeanMethods = false)
public class SampleProductInitializer {

	@Bean
	ApplicationRunner addSampleProducts(ProductService productService) {
		return args -> {
			productService.addProduct(new Electronics(null, "Laptop",
					new BigDecimal("1299.99"), 24, new BigDecimal("89.99")));
			productService.addProduct(new Electronics(null, "Smartphone",
					new BigDecimal("799.99"), 12, new BigDecimal("49.99")));
			productService.addProduct(new Electronics(null, "Headphones",
					new BigDecimal("149.99"), 12, new BigDecimal("19.99")));
			productService.addProduct(new Clothing(null, "T-Shirt",
					new BigDecimal("24.99"), "M", "Navy", new BigDecimal("10")));
			productService.addProduct(new Clothing(null, "Jeans",
					new BigDecimal("69.99"), "32", "Blue", new BigDecimal("15")));
			productService.addProduct(new Clothing(null, "Jacket",
					new BigDecimal("129.99"), "L", "Black", new BigDecimal("20")));
		};
	}
}
