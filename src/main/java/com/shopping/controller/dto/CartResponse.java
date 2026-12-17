package com.shopping.controller.dto;

import java.math.BigDecimal;
import java.util.List;

import com.shopping.entity.CartItem;
import com.shopping.entity.ShoppingCart;

public record CartResponse(Long customerId, List<CartItemResponse> items, BigDecimal total) {
	public CartResponse {
		items = List.copyOf(items);
	}

	public static CartResponse from(Long customerId, ShoppingCart cart) {
		List<CartItemResponse> items = cart.viewSelectedProducts().stream()
				.map(CartResponse::toResponse)
				.toList();
		return new CartResponse(customerId, items, cart.calculateTotalPrice());
	}

	private static CartItemResponse toResponse(CartItem item) {
		BigDecimal unitPrice = item.getProduct().calculatePrice();
		return new CartItemResponse(item.getProduct().getId(), item.getProduct().getName(),
				item.getQuantity(), unitPrice,
				unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())));
	}
}
