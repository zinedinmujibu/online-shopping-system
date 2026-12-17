package com.shopping.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.shopping.entity.Clothing;
import com.shopping.entity.Electronics;
import com.shopping.entity.Product;

@Service
public class ProductService {
	private final ArrayList<Product> products = new ArrayList<>();
	private long nextId = 1;

	public synchronized Product addProduct(Product product) {
		Objects.requireNonNull(product, "Product cannot be null");
		Product storedProduct = copyProduct(product);
		Long id = storedProduct.getId();

		if (id == null) {
			storedProduct.setId(generateId());
		} else {
			if (id <= 0) {
				throw new IllegalArgumentException("Product ID must be greater than zero");
			}
			if (products.stream().anyMatch(existing -> existing.getId().equals(id))) {
				throw new IllegalArgumentException("A product with ID " + id + " already exists");
			}
			if (id >= nextId) {
				nextId = id == Long.MAX_VALUE ? Long.MAX_VALUE : id + 1;
			}
		}

		products.add(storedProduct);
		return copyProduct(storedProduct);
	}

	private long generateId() {
		long candidate = nextId;
		for (long attempts = 0; attempts <= products.size(); attempts++) {
			if (!containsId(candidate)) {
				nextId = candidate == Long.MAX_VALUE ? 1 : candidate + 1;
				return candidate;
			}
			candidate = candidate == Long.MAX_VALUE ? 1 : candidate + 1;
		}
		throw new IllegalStateException("No more product IDs are available");
	}

	private boolean containsId(long id) {
		for (Product product : products) {
			if (product.getId() == id) {
				return true;
			}
		}
		return false;
	}

	public synchronized List<Product> getAllProducts() {
		return products.stream().map(ProductService::copyProduct).toList();
	}

	public synchronized Optional<Product> findProductById(Long id) {
		validateId(id);
		return products.stream()
				.filter(product -> product.getId().equals(id))
				.findFirst()
				.map(ProductService::copyProduct);
	}

	public synchronized List<Product> searchProductsByName(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("Product search name cannot be blank");
		}
		String query = name.trim().toLowerCase(Locale.ROOT);
		return products.stream()
				.filter(product -> product.getName().toLowerCase(Locale.ROOT).contains(query))
				.map(ProductService::copyProduct)
				.toList();
	}

	public synchronized boolean removeProductById(Long id) {
		validateId(id);
		return products.removeIf(product -> product.getId().equals(id));
	}

	public synchronized BigDecimal calculateFinalPrice(Long id) {
		validateId(id);
		Product product = products.stream()
				.filter(candidate -> candidate.getId().equals(id))
				.findFirst()
				.orElseThrow(() -> new ProductNotFoundException(id));
		return product.calculatePrice();
	}

	private void validateId(Long id) {
		if (id == null || id <= 0) {
			throw new IllegalArgumentException("Product ID must be greater than zero");
		}
	}

	private static Product copyProduct(Product product) {
		Objects.requireNonNull(product, "Product cannot be null");
		if (product instanceof Electronics electronics) {
			return new Electronics(electronics.getId(), electronics.getName(), electronics.getPrice(),
					electronics.getWarrantyMonths(), electronics.getWarrantyCharge());
		}
		if (product instanceof Clothing clothing) {
			return new Clothing(clothing.getId(), clothing.getName(), clothing.getPrice(),
					clothing.getSize(), clothing.getColor(), clothing.getDiscountPercentage());
		}
		throw new IllegalArgumentException("Only Electronics and Clothing products are supported");
	}
}
