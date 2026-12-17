package com.shopping.controller.forms;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class AddToCartForm {
	@NotNull
	@Positive
	private Long productId;

	@NotNull
	@Positive(message = "Quantity must be greater than zero.")
	private Integer quantity = 1;

	public Long getProductId() {
		return productId;
	}

	public void setProductId(Long productId) {
		this.productId = productId;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}
}
