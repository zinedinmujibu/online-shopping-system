package com.shopping.controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.Payment;

public record CheckoutResponse(
		Long checkoutId,
		Long customerId,
		List<PurchasedProductResponse> products,
		BigDecimal totalAmount,
		Payment.Status paymentStatus,
		Instant timestamp) {

	public CheckoutResponse {
		products = List.copyOf(products);
	}

	public static CheckoutResponse from(CheckoutRecord checkout) {
		List<PurchasedProductResponse> products = checkout.products().stream()
				.map(product -> new PurchasedProductResponse(product.productId(), product.name(),
						product.quantity(), product.unitPrice(), product.subtotal()))
				.toList();
		return new CheckoutResponse(checkout.checkoutId(), checkout.customerId(), products,
				checkout.totalAmount(), checkout.paymentStatus(), checkout.timestamp());
	}

	public record PurchasedProductResponse(
			Long productId,
			String name,
			int quantity,
			BigDecimal unitPrice,
			BigDecimal subtotal) {
	}
}
