package com.shopping.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.Clothing;
import com.shopping.entity.Customer;
import com.shopping.entity.Electronics;
import com.shopping.entity.Payment;
import com.shopping.entity.Payment.Status;
import com.shopping.entity.Product;

class CheckoutServiceTests {
	private CustomerService customerService;
	private ProductService productService;
	private CartService cartService;
	private Payment payment;
	private CheckoutService checkoutService;
	private Customer customer;
	private Customer otherCustomer;
	private Product electronics;
	private Product clothing;

	@BeforeEach
	void setUp() {
		customerService = new CustomerService();
		productService = new ProductService();
		cartService = new CartService(customerService, productService);
		payment = new Payment();
		checkoutService = new CheckoutService(customerService, productService, cartService, payment);
		customer = customerService.registerCustomer(
				new Customer(null, "Alex Morgan", "alex@example.com", "+15551230001"));
		otherCustomer = customerService.registerCustomer(
				new Customer(null, "Jordan Lee", "jordan@example.com", "+15551230002"));
		electronics = productService.addProduct(new Electronics(null, "Laptop",
				new BigDecimal("100.00"), 12, new BigDecimal("10.00")));
		clothing = productService.addProduct(new Clothing(null, "T-Shirt",
				new BigDecimal("50.00"), "M", "Blue", new BigDecimal("10")));
	}

	@Test
	void completesCheckoutWithPolymorphicPricesAndClearsCart() {
		cartService.addProduct(customer.getId(), electronics.getId(), 2);
		cartService.addProduct(customer.getId(), clothing.getId(), 3);

		CheckoutRecord checkout = checkoutService.checkout(customer.getId());

		assertEquals(Status.SUCCESS, checkout.paymentStatus());
		assertEquals(new BigDecimal("355.00"), checkout.totalAmount());
		assertEquals(2, checkout.products().size());
		assertEquals(new BigDecimal("110.00"), checkout.products().get(0).unitPrice());
		assertEquals(2, checkout.products().get(0).quantity());
		assertEquals(new BigDecimal("45.00"), checkout.products().get(1).unitPrice());
		assertTrue(cartService.getCart(customer.getId()).viewSelectedProducts().isEmpty());
	}

	@Test
	void rejectsEmptyCartAndMissingCustomer() {
		assertThrows(IllegalArgumentException.class, () -> checkoutService.checkout(customer.getId()));
		assertThrows(CustomerNotFoundException.class, () -> checkoutService.checkout(999L));
	}

	@Test
	void rejectsRemovedProductAndPreservesCart() {
		cartService.addProduct(customer.getId(), electronics.getId(), 1);
		productService.removeProductById(electronics.getId());

		assertThrows(ProductNotFoundException.class, () -> checkoutService.checkout(customer.getId()));
		assertEquals(1, cartService.getCart(customer.getId()).viewSelectedProducts().size());
	}

	@Test
	void recordsFailedPaymentWithoutClearingCart() {
		cartService.addProduct(customer.getId(), electronics.getId(), 1);
		Payment failedPayment = new Payment() {
			@Override
			public Status processPayment(BigDecimal amount) {
				return Status.FAILED;
			}
		};
		CheckoutService service = new CheckoutService(customerService, productService, cartService, failedPayment);

		CheckoutRecord checkout = service.checkout(customer.getId());

		assertEquals(Status.FAILED, checkout.paymentStatus());
		assertEquals(1, cartService.getCart(customer.getId()).viewSelectedProducts().size());
		assertEquals(1, service.getCheckouts(customer.getId()).size());
	}

	@Test
	void retainsCustomerScopedHistoryAndUniqueCheckoutIds() {
		cartService.addProduct(customer.getId(), electronics.getId(), 1);
		cartService.addProduct(otherCustomer.getId(), clothing.getId(), 1);

		CheckoutRecord first = checkoutService.checkout(customer.getId());
		CheckoutRecord second = checkoutService.checkout(otherCustomer.getId());

		assertTrue(first.checkoutId() > 0);
		assertTrue(second.checkoutId() > first.checkoutId());
		assertEquals(1, checkoutService.getCheckouts(customer.getId()).size());
		assertEquals(1, checkoutService.getCheckouts(otherCustomer.getId()).size());
		assertThrows(CheckoutNotFoundException.class,
				() -> checkoutService.getCheckout(customer.getId(), second.checkoutId()));
		assertEquals(first, checkoutService.getCheckout(customer.getId(), first.checkoutId()));
		assertThrows(UnsupportedOperationException.class, () -> first.products().clear());
	}

	@Test
	void concurrentCheckoutIsRejectedWhileFirstAttemptIsInProgress() throws Exception {
		cartService.addProduct(customer.getId(), electronics.getId(), 1);
		CountDownLatch paymentStarted = new CountDownLatch(1);
		CountDownLatch allowPaymentToFinish = new CountDownLatch(1);
		Payment blockingPayment = org.mockito.Mockito.mock(Payment.class);
		doAnswer(invocation -> {
			paymentStarted.countDown();
			assertTrue(allowPaymentToFinish.await(5, TimeUnit.SECONDS));
			return Status.SUCCESS;
		}).when(blockingPayment).processPayment(any(BigDecimal.class));
		CheckoutService service = new CheckoutService(customerService, productService, cartService, blockingPayment);
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			Future<CheckoutRecord> firstCheckout = executor.submit(() -> service.checkout(customer.getId()));
			assertTrue(paymentStarted.await(5, TimeUnit.SECONDS));
			assertThrows(CheckoutConflictException.class, () -> service.checkout(customer.getId()));
			allowPaymentToFinish.countDown();

			CheckoutRecord completed = firstCheckout.get(5, TimeUnit.SECONDS);
			assertEquals(Status.SUCCESS, completed.paymentStatus());
			assertTrue(cartService.getCart(customer.getId()).viewSelectedProducts().isEmpty());
			assertEquals(1, service.getCheckouts(customer.getId()).size());
		} finally {
			allowPaymentToFinish.countDown();
			executor.shutdownNow();
			assertTrue(executor.awaitTermination(Duration.ofSeconds(5).toMillis(), TimeUnit.MILLISECONDS));
		}
	}

	@Test
	void checkoutIdsRemainUniqueAcrossConcurrentCustomers() throws Exception {
		List<Customer> customers = new ArrayList<>();
		for (int index = 0; index < 6; index++) {
			Customer registered = customerService.registerCustomer(new Customer(null, "Customer " + index,
					"customer" + index + "@example.com", "+15551230010"));
			customers.add(registered);
			cartService.addProduct(registered.getId(), electronics.getId(), 1);
		}
		ExecutorService executor = Executors.newFixedThreadPool(customers.size());
		try {
			List<Future<CheckoutRecord>> results = new ArrayList<>();
			for (Customer registered : customers) {
				results.add(executor.submit(() -> checkoutService.checkout(registered.getId())));
			}
			Set<Long> ids = new HashSet<>();
			for (Future<CheckoutRecord> result : results) {
				ids.add(result.get(5, TimeUnit.SECONDS).checkoutId());
			}
			assertEquals(customers.size(), ids.size());
		} finally {
			executor.shutdownNow();
		}
	}
}
