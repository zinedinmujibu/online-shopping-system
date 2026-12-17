package com.shopping.controller.forms;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ElectronicsProductForm {
	@NotBlank(message = "Product name is required.")
	private String name;

	@NotNull(message = "Base price is required.")
	@DecimalMin(value = "0.0", message = "Base price cannot be negative.")
	private BigDecimal price;

	@Min(value = 0, message = "Warranty months cannot be negative.")
	private int warrantyMonths;

	@NotNull(message = "Warranty charge is required.")
	@DecimalMin(value = "0.0", message = "Warranty charge cannot be negative.")
	private BigDecimal warrantyCharge;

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

	public int getWarrantyMonths() {
		return warrantyMonths;
	}

	public void setWarrantyMonths(int warrantyMonths) {
		this.warrantyMonths = warrantyMonths;
	}

	public BigDecimal getWarrantyCharge() {
		return warrantyCharge;
	}

	public void setWarrantyCharge(BigDecimal warrantyCharge) {
		this.warrantyCharge = warrantyCharge;
	}
}
