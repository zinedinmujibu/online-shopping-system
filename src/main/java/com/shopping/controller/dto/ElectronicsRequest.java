package com.shopping.controller.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ElectronicsRequest(
		@NotBlank String name,
		@NotNull @DecimalMin("0.0") BigDecimal price,
		@Min(0) int warrantyMonths,
		@NotNull @DecimalMin("0.0") BigDecimal warrantyCharge) {
}
