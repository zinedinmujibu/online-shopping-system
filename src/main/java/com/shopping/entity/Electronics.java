package com.shopping.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class Electronics extends Product {
	private static final int MONEY_SCALE = 2;

	private int warrantyMonths;
	private BigDecimal warrantyCharge;

	public Electronics(Long id, String name, BigDecimal price, int warrantyMonths,
			BigDecimal warrantyCharge) {
		super(id, name, price);
		setWarrantyMonths(warrantyMonths);
		setWarrantyCharge(warrantyCharge);
	}

	public int getWarrantyMonths() {
		return warrantyMonths;
	}

	public void setWarrantyMonths(int warrantyMonths) {
		if (warrantyMonths < 0) {
			throw new IllegalArgumentException("Warranty months cannot be negative");
		}
		this.warrantyMonths = warrantyMonths;
	}

	public BigDecimal getWarrantyCharge() {
		return warrantyCharge;
	}

	public void setWarrantyCharge(BigDecimal warrantyCharge) {
		if (warrantyCharge == null || warrantyCharge.signum() < 0) {
			throw new IllegalArgumentException("Warranty charge must be zero or greater");
		}
		this.warrantyCharge = warrantyCharge;
	}

	@Override
	public BigDecimal calculatePrice() {
		return getPrice().add(Objects.requireNonNull(warrantyCharge))
				.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}
}
