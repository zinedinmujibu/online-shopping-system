package com.shopping.controller.dto;

import java.math.BigDecimal;

public record CartItemResponse(
		Long productId,
		String productName,
		int quantity,
		BigDecimal unitPrice,
		BigDecimal subtotal) {
}
