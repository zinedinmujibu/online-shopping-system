package com.shopping.controller.dto;

import com.shopping.entity.Customer;

public record CustomerResponse(Long id, String fullName, String email, String phoneNumber) {

	public static CustomerResponse from(Customer customer) {
		return new CustomerResponse(customer.getId(), customer.getFullName(),
				customer.getEmail(), customer.getPhoneNumber());
	}
}
