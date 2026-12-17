package com.shopping.controller.dto;

import java.math.BigDecimal;

import com.shopping.entity.Clothing;
import com.shopping.entity.Electronics;
import com.shopping.entity.Product;

public record ProductResponse(
		Long id,
		String category,
		String name,
		BigDecimal price,
		BigDecimal calculatedPrice,
		Integer warrantyMonths,
		BigDecimal warrantyCharge,
		String size,
		String color,
		BigDecimal discountPercentage) {

	public static ProductResponse from(Product product) {
		if (product instanceof Electronics electronics) {
			return new ProductResponse(product.getId(), "ELECTRONICS", product.getName(),
					product.getPrice(), product.calculatePrice(), electronics.getWarrantyMonths(),
					electronics.getWarrantyCharge(), null, null, null);
		}
		if (product instanceof Clothing clothing) {
			return new ProductResponse(product.getId(), "CLOTHING", product.getName(),
					product.getPrice(), product.calculatePrice(), null, null, clothing.getSize(),
					clothing.getColor(), clothing.getDiscountPercentage());
		}
		throw new IllegalArgumentException("Unsupported product category");
	}
}
