package com.shopping.entity;

import java.math.BigDecimal;

public abstract class Product {
	private Long id;
	private String name;
	private BigDecimal price;

	protected Product(Long id, String name, BigDecimal price) {
		setId(id);
		setName(name);
		setPrice(price);
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		if (id != null && id < 0) {
			throw new IllegalArgumentException("Product ID cannot be negative");
		}
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("Product name cannot be blank");
		}
		this.name = name.trim();
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		if (price == null || price.signum() < 0) {
			throw new IllegalArgumentException("Product price must be zero or greater");
		}
		this.price = price;
	}

	public abstract BigDecimal calculatePrice();
}
