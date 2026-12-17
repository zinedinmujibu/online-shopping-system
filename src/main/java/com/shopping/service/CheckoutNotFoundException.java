package com.shopping.service;

public class CheckoutNotFoundException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public CheckoutNotFoundException(Long customerId, Long checkoutId) {
		super("Checkout " + checkoutId + " was not found for customer " + customerId);
	}
}
