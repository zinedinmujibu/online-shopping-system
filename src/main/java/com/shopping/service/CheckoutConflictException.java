package com.shopping.service;

public class CheckoutConflictException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public CheckoutConflictException(String message) {
		super(message);
	}
}
