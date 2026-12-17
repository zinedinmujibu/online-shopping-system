package com.shopping.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record CheckoutRecord(
		Long checkoutId,
		Long customerId,
		List<PurchasedProduct> products,
		BigDecimal totalAmount,
		Payment.Status paymentStatus,
		Instant timestamp) {

	public CheckoutRecord {
		if (checkoutId == null || checkoutId <= 0) {
			throw new IllegalArgumentException("Checkout ID must be greater than zero");
		}
		if (customerId == null || customerId <= 0) {
			throw new IllegalArgumentException("Customer ID must be greater than zero");
		}
		products = List.copyOf(Objects.requireNonNull(products, "Purchased products cannot be null"));
		if (products.isEmpty()) {
			throw new IllegalArgumentException("Purchased products cannot be empty");
		}
		Objects.requireNonNull(totalAmount, "Checkout total cannot be null");
		Objects.requireNonNull(paymentStatus, "Payment status cannot be null");
		Objects.requireNonNull(timestamp, "Checkout timestamp cannot be null");
	}

	public record PurchasedProduct(
			Long productId,
			String name,
			int quantity,
			BigDecimal unitPrice,
			BigDecimal subtotal) {

		public PurchasedProduct {
			if (productId == null || productId <= 0) {
				throw new IllegalArgumentException("Product ID must be greater than zero");
			}
			if (name == null || name.isBlank()) {
				throw new IllegalArgumentException("Product name cannot be blank");
			}
			if (quantity <= 0) {
				throw new IllegalArgumentException("Quantity must be greater than zero");
			}
			Objects.requireNonNull(unitPrice, "Unit price cannot be null");
			Objects.requireNonNull(subtotal, "Subtotal cannot be null");
		}
	}
}
