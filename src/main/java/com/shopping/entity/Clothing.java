package com.shopping.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class Clothing extends Product {
	private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
	private static final int MONEY_SCALE = 2;

	private String size;
	private String color;
	private BigDecimal discountPercentage;

	public Clothing(Long id, String name, BigDecimal price, String size, String color,
			BigDecimal discountPercentage) {
		super(id, name, price);
		setSize(size);
		setColor(color);
		setDiscountPercentage(discountPercentage);
	}

	public String getSize() {
		return size;
	}

	public void setSize(String size) {
		if (size == null || size.isBlank()) {
			throw new IllegalArgumentException("Clothing size cannot be blank");
		}
		this.size = size.trim();
	}

	public String getColor() {
		return color;
	}

	public void setColor(String color) {
		if (color == null || color.isBlank()) {
			throw new IllegalArgumentException("Clothing color cannot be blank");
		}
		this.color = color.trim();
	}

	public BigDecimal getDiscountPercentage() {
		return discountPercentage;
	}

	public void setDiscountPercentage(BigDecimal discountPercentage) {
		if (discountPercentage == null
				|| discountPercentage.compareTo(BigDecimal.ZERO) < 0
				|| discountPercentage.compareTo(ONE_HUNDRED) > 0) {
			throw new IllegalArgumentException("Discount percentage must be between 0 and 100");
		}
		this.discountPercentage = discountPercentage;
	}

	@Override
	public BigDecimal calculatePrice() {
		BigDecimal discount = getPrice()
				.multiply(Objects.requireNonNull(discountPercentage))
				.divide(ONE_HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
		return getPrice().subtract(discount).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}
}
