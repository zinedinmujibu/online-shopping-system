package com.shopping.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;

import com.shopping.entity.CartItem;
import com.shopping.entity.Clothing;
import com.shopping.entity.Electronics;
import com.shopping.entity.Product;
import com.shopping.entity.ShoppingCart;

@Service
public class CartService {
	private final CustomerService customerService;
	private final ProductService productService;
	private final Map<Long, ShoppingCart> carts = new HashMap<>();

	public CartService(CustomerService customerService, ProductService productService) {
		this.customerService = customerService;
		this.productService = productService;
	}

	public synchronized ShoppingCart getCart(Long customerId) {
		requireCustomer(customerId);
		return copyCart(carts.computeIfAbsent(customerId, ignored -> new ShoppingCart()));
	}

	public synchronized ShoppingCart addProduct(Long customerId, Long productId, int quantity) {
		requireCustomer(customerId);
		requirePositiveQuantity(quantity);
		Product product = requireProduct(productId);
		ShoppingCart cart = carts.computeIfAbsent(customerId, ignored -> new ShoppingCart());
		cart.addProduct(product, quantity);
		return copyCart(cart);
	}

	public synchronized ShoppingCart updateQuantity(Long customerId, Long productId, int quantity) {
		requireCustomer(customerId);
		requirePositiveQuantity(quantity);
		Product product = requireProduct(productId);
		ShoppingCart cart = carts.get(customerId);
		if (cart == null || !cart.updateQuantity(productId, quantity)) {
			throw new CartItemNotFoundException(customerId, product.getId());
		}
		return copyCart(cart);
	}

	public synchronized ShoppingCart removeProduct(Long customerId, Long productId) {
		requireCustomer(customerId);
		requirePositiveId(productId, "Product");
		ShoppingCart cart = carts.get(customerId);
		if (cart == null || !cart.removeProductById(productId)) {
			throw new CartItemNotFoundException(customerId, productId);
		}
		return copyCart(cart);
	}

	public synchronized ShoppingCart clearCart(Long customerId) {
		requireCustomer(customerId);
		ShoppingCart cart = carts.computeIfAbsent(customerId, ignored -> new ShoppingCart());
		cart.clear();
		return copyCart(cart);
	}

	public synchronized <T> T withCustomerCartLock(Long customerId, Supplier<T> operation) {
		requireCustomer(customerId);
		Objects.requireNonNull(operation, "Cart operation cannot be null");
		return operation.get();
	}

	private void requireCustomer(Long customerId) {
		requirePositiveId(customerId, "Customer");
		if (customerService.findCustomerById(customerId).isEmpty()) {
			throw new CustomerNotFoundException(customerId);
		}
	}

	private Product requireProduct(Long productId) {
		requirePositiveId(productId, "Product");
		return productService.findProductById(productId)
				.orElseThrow(() -> new ProductNotFoundException(productId));
	}

	private void requirePositiveId(Long id, String resourceName) {
		if (id == null || id <= 0) {
			throw new IllegalArgumentException(resourceName + " ID must be greater than zero");
		}
	}

	private void requirePositiveQuantity(int quantity) {
		if (quantity <= 0) {
			throw new IllegalArgumentException("Quantity must be greater than zero");
		}
	}

	private ShoppingCart copyCart(ShoppingCart source) {
		ShoppingCart copy = new ShoppingCart();
		for (CartItem item : source.viewSelectedProducts()) {
			copy.addProduct(copyProduct(item.getProduct()), item.getQuantity());
		}
		return copy;
	}

	private Product copyProduct(Product product) {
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
