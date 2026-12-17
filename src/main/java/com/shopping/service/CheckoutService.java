package com.shopping.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.shopping.entity.CartItem;
import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.CheckoutRecord.PurchasedProduct;
import com.shopping.entity.Payment;
import com.shopping.entity.Payment.Status;
import com.shopping.entity.Product;
import com.shopping.entity.ShoppingCart;

@Service
public class CheckoutService {
	private static final int MONEY_SCALE = 2;

	private final CustomerService customerService;
	private final ProductService productService;
	private final CartService cartService;
	private final Payment payment;
	private final Map<Long, List<CheckoutRecord>> checkoutsByCustomer = new HashMap<>();
	private final Set<Long> customersCheckingOut = new HashSet<>();
	private long nextCheckoutId = 1;

	public CheckoutService(CustomerService customerService, ProductService productService,
			CartService cartService, Payment payment) {
		this.customerService = customerService;
		this.productService = productService;
		this.cartService = cartService;
		this.payment = payment;
	}

	public CheckoutRecord checkout(Long customerId) {
		requireCustomer(customerId);
		synchronized (customersCheckingOut) {
			if (!customersCheckingOut.add(customerId)) {
				throw new CheckoutConflictException("A checkout is already in progress for this customer");
			}
		}

		try {
			return cartService.withCustomerCartLock(customerId, () -> processCheckout(customerId));
		} finally {
			synchronized (customersCheckingOut) {
				customersCheckingOut.remove(customerId);
			}
		}
	}

	public List<CheckoutRecord> getCheckouts(Long customerId) {
		requireCustomer(customerId);
		synchronized (checkoutsByCustomer) {
			return List.copyOf(checkoutsByCustomer.getOrDefault(customerId, List.of()));
		}
	}

	public CheckoutRecord getCheckout(Long customerId, Long checkoutId) {
		requireCustomer(customerId);
		requirePositiveId(checkoutId, "Checkout");
		synchronized (checkoutsByCustomer) {
			return checkoutsByCustomer.getOrDefault(customerId, List.of()).stream()
					.filter(checkout -> checkout.checkoutId().equals(checkoutId))
					.findFirst()
					.orElseThrow(() -> new CheckoutNotFoundException(customerId, checkoutId));
		}
	}

	private CheckoutRecord processCheckout(Long customerId) {
		ShoppingCart cart = cartService.getCart(customerId);
		List<CartItem> cartItems = cart.viewSelectedProducts();
		if (cartItems.isEmpty()) {
			throw new IllegalArgumentException("Cannot check out an empty cart");
		}

		List<PurchasedProduct> purchasedProducts = new ArrayList<>();
		BigDecimal total = BigDecimal.ZERO;
		for (CartItem item : cartItems) {
			if (item.getQuantity() <= 0) {
				throw new IllegalArgumentException("Cart item quantity must be greater than zero");
			}
			Long productId = item.getProduct().getId();
			if (productId == null || productId <= 0) {
				throw new IllegalArgumentException("Cart contains a product with an invalid ID");
			}
			Product product = productService.findProductById(productId)
					.orElseThrow(() -> new ProductNotFoundException(productId));
			BigDecimal unitPrice = product.calculatePrice().setScale(MONEY_SCALE, RoundingMode.HALF_UP);
			BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()))
					.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
			total = total.add(subtotal);
			purchasedProducts.add(new PurchasedProduct(productId, product.getName(),
					item.getQuantity(), unitPrice, subtotal));
		}

		total = total.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
		Status paymentStatus = payment.processPayment(total);
		CheckoutRecord checkout = new CheckoutRecord(nextId(), customerId, purchasedProducts,
				total, paymentStatus, Instant.now());
		storeCheckout(checkout);
		if (paymentStatus == Status.SUCCESS) {
			cartService.clearCart(customerId);
		}
		return checkout;
	}

	private synchronized long nextId() {
		if (nextCheckoutId <= 0) {
			throw new CheckoutConflictException("No more checkout IDs are available");
		}
		long checkoutId = nextCheckoutId;
		nextCheckoutId = checkoutId == Long.MAX_VALUE ? 0 : checkoutId + 1;
		return checkoutId;
	}

	private void storeCheckout(CheckoutRecord checkout) {
		synchronized (checkoutsByCustomer) {
			checkoutsByCustomer.computeIfAbsent(checkout.customerId(), ignored -> new ArrayList<>())
					.add(checkout);
		}
	}

	private void requireCustomer(Long customerId) {
		requirePositiveId(customerId, "Customer");
		if (customerService.findCustomerById(customerId).isEmpty()) {
			throw new CustomerNotFoundException(customerId);
		}
	}

	private void requirePositiveId(Long id, String resourceName) {
		if (id == null || id <= 0) {
			throw new IllegalArgumentException(resourceName + " ID must be greater than zero");
		}
	}
}
