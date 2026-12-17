package com.shopping.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record PurchaseReceipt(
		String receiptNumber,
		Long checkoutId,
		Long customerId,
		String customerName,
		String customerEmail,
		Instant purchaseDateTime,
		List<ReceiptProduct> products,
		BigDecimal grandTotal,
		Payment.Status paymentStatus) {

	public PurchaseReceipt {
		if (receiptNumber == null || receiptNumber.isBlank()) {
			throw new IllegalArgumentException("Receipt number cannot be blank");
		}
		if (checkoutId == null || checkoutId <= 0) {
			throw new IllegalArgumentException("Checkout ID must be greater than zero");
		}
		if (customerId == null || customerId <= 0) {
			throw new IllegalArgumentException("Customer ID must be greater than zero");
		}
		if (customerName == null || customerName.isBlank()) {
			throw new IllegalArgumentException("Customer name cannot be blank");
		}
		if (customerEmail == null || customerEmail.isBlank()) {
			throw new IllegalArgumentException("Customer email cannot be blank");
		}
		Objects.requireNonNull(purchaseDateTime, "Purchase date and time cannot be null");
		products = List.copyOf(Objects.requireNonNull(products, "Receipt products cannot be null"));
		if (products.isEmpty()) {
			throw new IllegalArgumentException("Receipt products cannot be empty");
		}
		Objects.requireNonNull(grandTotal, "Receipt total cannot be null");
		Objects.requireNonNull(paymentStatus, "Payment status cannot be null");
	}

	public record ReceiptProduct(
			Long productId,
			String name,
			int quantity,
			BigDecimal unitPrice,
			BigDecimal subtotal) {

		public ReceiptProduct {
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
