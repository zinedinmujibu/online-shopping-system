package com.shopping.controller.forms;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ClothingProductForm {
	@NotBlank(message = "Product name is required.")
	private String name;

	@NotNull(message = "Base price is required.")
	@DecimalMin(value = "0.0", message = "Base price cannot be negative.")
	private BigDecimal price;

	@NotBlank(message = "Size is required.")
	private String size;

	@NotBlank(message = "Color is required.")
	private String color;

	@NotNull(message = "Discount is required.")
	@DecimalMin(value = "0.0", message = "Discount cannot be negative.")
	@DecimalMax(value = "100.0", message = "Discount cannot exceed 100%.")
	private BigDecimal discountPercentage;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public String getSize() {
		return size;
	}

	public void setSize(String size) {
		this.size = size;
	}

	public String getColor() {
		return color;
	}

	public void setColor(String color) {
		this.color = color;
	}

	public BigDecimal getDiscountPercentage() {
		return discountPercentage;
	}

	public void setDiscountPercentage(BigDecimal discountPercentage) {
		this.discountPercentage = discountPercentage;
	}
}
