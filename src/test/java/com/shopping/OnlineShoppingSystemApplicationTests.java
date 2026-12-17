package com.shopping;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.shopping.service.CustomerService;
import com.shopping.service.ProductService;

@SpringBootTest
class OnlineShoppingSystemApplicationTests {
	@Autowired
	private ProductService productService;

	@Autowired
	private CustomerService customerService;

	@Test
	void contextLoads() {
	}

	@Test
	void sampleProductsAreLoadedOnceAtStartup() {
		org.junit.jupiter.api.Assertions.assertEquals(6, productService.getAllProducts().size());
	}

	@Test
	void sampleCustomersAreLoadedOnceAtStartup() {
		org.junit.jupiter.api.Assertions.assertEquals(3, customerService.getAllCustomers().size());
		org.junit.jupiter.api.Assertions.assertTrue(customerService.getAllCustomers().stream()
				.allMatch(customer -> customer.getEmail().endsWith("@example.com")));
	}
}
