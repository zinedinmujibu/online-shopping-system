package com.shopping.service;

public class CustomerNotFoundException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public CustomerNotFoundException(Long id) {
		super("Customer with ID " + id + " was not found");
	}

	public CustomerNotFoundException(String email) {
		super("Customer with email " + email + " was not found");
	}
}
