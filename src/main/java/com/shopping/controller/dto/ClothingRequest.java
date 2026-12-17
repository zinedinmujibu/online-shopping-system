package com.shopping.controller.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ClothingRequest(
		@NotBlank String name,
		@NotNull @DecimalMin("0.0") BigDecimal price,
		@NotBlank String size,
		@NotBlank String color,
		@NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal discountPercentage) {
}
