package com.shopping.service;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.shopping.entity.Customer;

@Configuration(proxyBeanMethods = false)
public class CustomerSampleInitializer {

	@Bean
	ApplicationRunner addSampleCustomers(CustomerService customerService) {
		return args -> {
			customerService.registerCustomer(new Customer(null, "Alex Morgan",
					"alex.morgan@example.com", "+15551230001"));
			customerService.registerCustomer(new Customer(null, "Jordan Lee",
					"jordan.lee@example.com", "+15551230002"));
			customerService.registerCustomer(new Customer(null, "Taylor Rivera",
					"taylor.rivera@example.com", "+15551230003"));
		};
	}
}
