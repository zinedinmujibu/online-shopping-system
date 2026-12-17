package com.shopping.service;

public class CustomerEmailConflictException extends IllegalArgumentException {
	private static final long serialVersionUID = 1L;

	public CustomerEmailConflictException(String email) {
		super("A customer with email " + email + " already exists");
	}
}
