package com.shopping.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.shopping.entity.CartItem;
import com.shopping.entity.Clothing;
import com.shopping.entity.Customer;
import com.shopping.entity.Electronics;
import com.shopping.entity.Product;
import com.shopping.entity.ShoppingCart;

class CartServiceTests {
	private CustomerService customerService;
	private ProductService productService;
	private CartService cartService;
	private Customer firstCustomer;
	private Customer secondCustomer;
	private Product electronics;
	private Product clothing;

	@BeforeEach
	void setUp() {
		customerService = new CustomerService();
		productService = new ProductService();
		cartService = new CartService(customerService, productService);

		firstCustomer = customerService.registerCustomer(
				new Customer(null, "Alex Morgan", "alex@example.com", "+15551230001"));
		secondCustomer = customerService.registerCustomer(
				new Customer(null, "Jordan Lee", "jordan@example.com", "+15551230002"));
		electronics = productService.addProduct(new Electronics(null, "Laptop",
				new BigDecimal("100.00"), 12, new BigDecimal("10.00")));
		clothing = productService.addProduct(new Clothing(null, "T-Shirt",
				new BigDecimal("50.00"), "M", "Blue", new BigDecimal("10")));
	}

	@Test
	void createsIndependentEmptyCartForExistingCustomer() {
		ShoppingCart cart = cartService.getCart(firstCustomer.getId());

		assertTrue(cart.viewSelectedProducts().isEmpty());
		assertEquals(new BigDecimal("0.00"), cart.calculateTotalPrice());
	}

	@Test
	void addsElectronicsAndClothingWithPolymorphicPrices() {
		ShoppingCart cart = cartService.addProduct(firstCustomer.getId(), electronics.getId(), 1);
		cart = cartService.addProduct(firstCustomer.getId(), clothing.getId(), 1);

		assertEquals(new BigDecimal("155.00"), cart.calculateTotalPrice());
		assertEquals(2, cart.viewSelectedProducts().size());
	}

	@Test
	void addingSameProductAgainIncreasesQuantityWithoutDuplicateLine() {
		cartService.addProduct(firstCustomer.getId(), electronics.getId(), 2);
		ShoppingCart cart = cartService.addProduct(firstCustomer.getId(), electronics.getId(), 3);

		assertEquals(1, cart.viewSelectedProducts().size());
		assertEquals(5, cart.viewSelectedProducts().get(0).getQuantity());
		assertEquals(new BigDecimal("550.00"), cart.calculateTotalPrice());
	}

	@Test
	void updatesQuantityOfExistingItem() {
		cartService.addProduct(firstCustomer.getId(), electronics.getId(), 2);

		ShoppingCart cart = cartService.updateQuantity(firstCustomer.getId(), electronics.getId(), 4);

		assertEquals(4, cart.viewSelectedProducts().get(0).getQuantity());
		assertEquals(new BigDecimal("440.00"), cart.calculateTotalPrice());
	}

	@Test
	void removesProductFromCart() {
		cartService.addProduct(firstCustomer.getId(), electronics.getId(), 1);

		ShoppingCart cart = cartService.removeProduct(firstCustomer.getId(), electronics.getId());

		assertTrue(cart.viewSelectedProducts().isEmpty());
	}

	@Test
	void clearsOnlySelectedCustomersCart() {
		cartService.addProduct(firstCustomer.getId(), electronics.getId(), 1);
		cartService.addProduct(secondCustomer.getId(), clothing.getId(), 2);

		ShoppingCart cleared = cartService.clearCart(firstCustomer.getId());

		assertTrue(cleared.viewSelectedProducts().isEmpty());
		assertEquals(1, cartService.getCart(secondCustomer.getId()).viewSelectedProducts().size());
	}

	@Test
	void calculatesTotalUsingEachProductsOverriddenPriceMethod() {
		cartService.addProduct(firstCustomer.getId(), electronics.getId(), 2);
		ShoppingCart cart = cartService.addProduct(firstCustomer.getId(), clothing.getId(), 3);

		assertEquals(new BigDecimal("355.00"), cart.calculateTotalPrice());
	}

	@Test
	void rejectsInvalidQuantitiesAndIds() {
		assertThrows(IllegalArgumentException.class,
				() -> cartService.addProduct(firstCustomer.getId(), electronics.getId(), 0));
		assertThrows(IllegalArgumentException.class,
				() -> cartService.updateQuantity(firstCustomer.getId(), electronics.getId(), -1));
		assertThrows(IllegalArgumentException.class,
				() -> cartService.getCart(0L));
		assertThrows(IllegalArgumentException.class,
				() -> cartService.addProduct(firstCustomer.getId(), 0L, 1));
	}

	@Test
	void rejectsMissingCustomersAndProducts() {
		assertThrows(CustomerNotFoundException.class, () -> cartService.getCart(999L));
		assertThrows(CustomerNotFoundException.class,
				() -> cartService.addProduct(999L, electronics.getId(), 1));
		assertThrows(ProductNotFoundException.class,
				() -> cartService.addProduct(firstCustomer.getId(), 999L, 1));
		assertThrows(ProductNotFoundException.class,
				() -> cartService.updateQuantity(firstCustomer.getId(), 999L, 1));
	}

	@Test
	void keepsCustomerCartsIsolated() {
		cartService.addProduct(firstCustomer.getId(), electronics.getId(), 1);
		cartService.addProduct(secondCustomer.getId(), clothing.getId(), 2);

		assertEquals(electronics.getId(),
				cartService.getCart(firstCustomer.getId()).viewSelectedProducts().get(0)
						.getProduct().getId());
		assertEquals(clothing.getId(),
				cartService.getCart(secondCustomer.getId()).viewSelectedProducts().get(0)
						.getProduct().getId());
		assertEquals(new BigDecimal("110.00"),
				cartService.getCart(firstCustomer.getId()).calculateTotalPrice());
		assertEquals(new BigDecimal("90.00"),
				cartService.getCart(secondCustomer.getId()).calculateTotalPrice());
	}

	@Test
	void returnsDefensiveCartCopies() {
		cartService.addProduct(firstCustomer.getId(), electronics.getId(), 1);
		ShoppingCart copy = cartService.getCart(firstCustomer.getId());
		CartItem item = copy.viewSelectedProducts().get(0);
		item.getProduct().setName("Mutated copy");
		copy.clear();

		ShoppingCart storedView = cartService.getCart(firstCustomer.getId());
		assertEquals("Laptop", storedView.viewSelectedProducts().get(0).getProduct().getName());
		assertEquals(1, storedView.viewSelectedProducts().get(0).getQuantity());
	}

	@Test
	void rejectsQuantityOverflowWhenAddingExistingProduct() {
		cartService.addProduct(firstCustomer.getId(), electronics.getId(), Integer.MAX_VALUE);

		assertThrows(IllegalArgumentException.class,
				() -> cartService.addProduct(firstCustomer.getId(), electronics.getId(), 1));
		assertEquals(Integer.MAX_VALUE,
				cartService.getCart(firstCustomer.getId()).viewSelectedProducts().get(0).getQuantity());
	}

	@Test
	void concurrentAddsAreAtomicAndDoNotCreateDuplicateLines() throws Exception {
		int threadCount = 8;
		int additionsPerThread = 100;
		ExecutorService executor = Executors.newFixedThreadPool(threadCount);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<?>> tasks = new ArrayList<>();
		try {
			for (int thread = 0; thread < threadCount; thread++) {
				tasks.add(executor.submit(() -> {
					start.await();
					for (int addition = 0; addition < additionsPerThread; addition++) {
						cartService.addProduct(firstCustomer.getId(), electronics.getId(), 1);
					}
					return null;
				}));
			}
			start.countDown();
			for (Future<?> task : tasks) {
				task.get();
			}
		} finally {
			executor.shutdownNow();
		}

		ShoppingCart cart = cartService.getCart(firstCustomer.getId());
		assertEquals(1, cart.viewSelectedProducts().size());
		assertEquals(threadCount * additionsPerThread,
				cart.viewSelectedProducts().get(0).getQuantity());
		assertEquals(new BigDecimal("88000.00"), cart.calculateTotalPrice());
	}
}
