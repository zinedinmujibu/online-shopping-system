package com.shopping.service;

public class CartItemNotFoundException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public CartItemNotFoundException(Long customerId, Long productId) {
		super("Product with ID " + productId + " was not found in customer " + customerId + "'s cart");
	}
}
