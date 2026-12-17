package com.shopping.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ShoppingCart {
	private static final int MONEY_SCALE = 2;

	private final List<CartItem> items = new ArrayList<>();

	public synchronized void addProduct(Product product) {
		addProduct(product, 1);
	}

	public synchronized void addProduct(Product product, int quantity) {
		CartItem newItem = new CartItem(product, quantity);
		for (int index = 0; index < items.size(); index++) {
			CartItem existingItem = items.get(index);
			if (sameProduct(existingItem.getProduct(), product)) {
				if (quantity > Integer.MAX_VALUE - existingItem.getQuantity()) {
					throw new IllegalArgumentException("Cart item quantity exceeds the maximum supported value");
				}
				items.set(index, new CartItem(existingItem.getProduct(),
						existingItem.getQuantity() + quantity));
				return;
			}
		}
		items.add(newItem);
	}

	public synchronized boolean removeProduct(Product product) {
		Objects.requireNonNull(product, "Product cannot be null");
		return items.removeIf(item -> sameProduct(item.getProduct(), product));
	}

	public synchronized boolean removeProductById(Long productId) {
		Objects.requireNonNull(productId, "Product ID cannot be null");
		return items.removeIf(item -> productId.equals(item.getProduct().getId()));
	}

	public synchronized boolean updateQuantity(Long productId, int quantity) {
		Objects.requireNonNull(productId, "Product ID cannot be null");
		if (quantity <= 0) {
			throw new IllegalArgumentException("Quantity must be greater than zero");
		}
		for (int index = 0; index < items.size(); index++) {
			CartItem item = items.get(index);
			if (productId.equals(item.getProduct().getId())) {
				items.set(index, new CartItem(item.getProduct(), quantity));
				return true;
			}
		}
		return false;
	}

	public synchronized List<CartItem> viewSelectedProducts() {
		return List.copyOf(items);
	}

	public synchronized BigDecimal calculateTotalPrice() {
		BigDecimal total = items.stream()
				.map(CartItem::calculateSubtotal)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		return total.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}

	public synchronized void clear() {
		items.clear();
	}

	private boolean sameProduct(Product first, Product second) {
		if (first.getId() != null && second.getId() != null) {
			return first.getId().equals(second.getId());
		}
		return first == second;
	}
}
