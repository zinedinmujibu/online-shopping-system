package com.shopping.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.Clothing;
import com.shopping.entity.Customer;
import com.shopping.entity.Electronics;
import com.shopping.entity.Payment;
import com.shopping.entity.Payment.Status;
import com.shopping.entity.Product;
import com.shopping.entity.PurchaseReceipt;

class ReceiptServiceTests {
	private CustomerService customerService;
	private ProductService productService;
	private CartService cartService;
	private CheckoutService checkoutService;
	private ReceiptService receiptService;
	private Customer customer;
	private Customer otherCustomer;
	private Product electronics;
	private Product clothing;

	@BeforeEach
	void setUp() {
		customerService = new CustomerService();
		productService = new ProductService();
		cartService = new CartService(customerService, productService);
		checkoutService = new CheckoutService(customerService, productService, cartService, new Payment());
		receiptService = new ReceiptService(checkoutService, customerService);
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
	void generatesReceiptFromSuccessfulCheckoutSnapshot() {
		cartService.addProduct(customer.getId(), electronics.getId(), 2);
		cartService.addProduct(customer.getId(), clothing.getId(), 3);
		CheckoutRecord checkout = checkoutService.checkout(customer.getId());
		productService.removeProductById(electronics.getId());
		productService.removeProductById(clothing.getId());

		PurchaseReceipt receipt = receiptService.getReceipt(customer.getId(), checkout.checkoutId());

		assertEquals("RCP-00000001", receipt.receiptNumber());
		assertEquals(checkout.checkoutId(), receipt.checkoutId());
		assertEquals(customer.getId(), receipt.customerId());
		assertEquals("Alex Morgan", receipt.customerName());
		assertEquals("alex@example.com", receipt.customerEmail());
		assertEquals(checkout.timestamp(), receipt.purchaseDateTime());
		assertEquals(Status.SUCCESS, receipt.paymentStatus());
		assertEquals(new BigDecimal("355.00"), receipt.grandTotal());
		assertEquals(2, receipt.products().size());
		assertEquals(electronics.getId(), receipt.products().get(0).productId());
		assertEquals("Laptop", receipt.products().get(0).name());
		assertEquals(2, receipt.products().get(0).quantity());
		assertEquals(new BigDecimal("110.00"), receipt.products().get(0).unitPrice());
		assertEquals(new BigDecimal("220.00"), receipt.products().get(0).subtotal());
		assertEquals("T-Shirt", receipt.products().get(1).name());
		assertEquals(3, receipt.products().get(1).quantity());
		assertEquals(new BigDecimal("45.00"), receipt.products().get(1).unitPrice());
		assertEquals(new BigDecimal("135.00"), receipt.products().get(1).subtotal());
		assertThrows(UnsupportedOperationException.class, () -> receipt.products().clear());
	}

	@Test
	void returnsStableReceiptNumberAndUniqueNumbersForDifferentCheckouts() {
		CheckoutRecord firstCheckout = successfulCheckout(customer, electronics, 1);
		CheckoutRecord secondCheckout = successfulCheckout(customer, clothing, 1);

		PurchaseReceipt firstReceipt = receiptService.getReceipt(customer.getId(), firstCheckout.checkoutId());
		PurchaseReceipt repeatedReceipt = receiptService.getReceipt(customer.getId(), firstCheckout.checkoutId());
		PurchaseReceipt secondReceipt = receiptService.getReceipt(customer.getId(), secondCheckout.checkoutId());

		assertEquals(firstReceipt.receiptNumber(), repeatedReceipt.receiptNumber());
		assertEquals(firstReceipt, repeatedReceipt);
		assertTrue(!firstReceipt.receiptNumber().equals(secondReceipt.receiptNumber()));
		assertEquals(2, receiptService.getReceipts(customer.getId()).size());
	}

	@Test
	void receiptNumbersRemainUniqueUnderConcurrentRequests() throws Exception {
		CheckoutRecord checkout = successfulCheckout(customer, electronics, 1);
		ExecutorService executor = Executors.newFixedThreadPool(8);
		try {
			List<Future<PurchaseReceipt>> requests = new ArrayList<>();
			for (int index = 0; index < 24; index++) {
				requests.add(executor.submit(
						() -> receiptService.getReceipt(customer.getId(), checkout.checkoutId())));
			}
			Set<String> receiptNumbers = new HashSet<>();
			for (Future<PurchaseReceipt> request : requests) {
				receiptNumbers.add(request.get().receiptNumber());
			}
			assertEquals(Set.of("RCP-00000001"), receiptNumbers);
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void generatesDifferentReceiptNumbersForConcurrentCheckouts() throws Exception {
		Customer thirdCustomer = customerService.registerCustomer(
				new Customer(null, "Taylor Kim", "taylor@example.com", "+15551230003"));
		CheckoutRecord firstCheckout = successfulCheckout(customer, electronics, 1);
		CheckoutRecord secondCheckout = successfulCheckout(thirdCustomer, clothing, 1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<PurchaseReceipt> first = executor.submit(
					() -> receiptService.getReceipt(customer.getId(), firstCheckout.checkoutId()));
			Future<PurchaseReceipt> second = executor.submit(
					() -> receiptService.getReceipt(thirdCustomer.getId(), secondCheckout.checkoutId()));
			assertTrue(!first.get().receiptNumber().equals(second.get().receiptNumber()));
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void rejectsFailedPaymentAndScopesReceiptsToTheCustomer() {
		Payment failedPayment = new Payment() {
			@Override
			public Status processPayment(BigDecimal amount) {
				return Status.FAILED;
			}
		};
		CheckoutService failingCheckoutService = new CheckoutService(customerService, productService,
				cartService, failedPayment);
		ReceiptService failingReceiptService = new ReceiptService(failingCheckoutService, customerService);
		cartService.addProduct(customer.getId(), electronics.getId(), 1);
		CheckoutRecord failedCheckout = failingCheckoutService.checkout(customer.getId());

		assertThrows(CheckoutConflictException.class,
				() -> failingReceiptService.getReceipt(customer.getId(), failedCheckout.checkoutId()));
		assertThrows(CheckoutNotFoundException.class,
				() -> receiptService.getReceipt(otherCustomer.getId(), failedCheckout.checkoutId()));
	}

	@Test
	void rejectsMissingCustomerAndCheckout() {
		assertThrows(CustomerNotFoundException.class, () -> receiptService.getReceipts(999L));
		assertThrows(CustomerNotFoundException.class, () -> receiptService.getReceipt(999L, 1L));
		assertThrows(CheckoutNotFoundException.class, () -> receiptService.getReceipt(customer.getId(), 999L));
		assertThrows(IllegalArgumentException.class, () -> receiptService.getReceipt(customer.getId(), 0L));
	}

	@Test
	void listsReceiptsOnlyForSuccessfulCheckouts() {
		AtomicInteger paymentAttempts = new AtomicInteger();
		Payment sequencedPayment = new Payment() {
			@Override
			public Status processPayment(BigDecimal amount) {
				return paymentAttempts.getAndIncrement() == 0 ? Status.SUCCESS : Status.FAILED;
			}
		};
		CheckoutService sequencedCheckoutService = new CheckoutService(customerService, productService,
				cartService, sequencedPayment);
		ReceiptService listService = new ReceiptService(sequencedCheckoutService, customerService);
		cartService.addProduct(customer.getId(), electronics.getId(), 1);
		sequencedCheckoutService.checkout(customer.getId());
		cartService.addProduct(customer.getId(), clothing.getId(), 1);
		sequencedCheckoutService.checkout(customer.getId());

		List<PurchaseReceipt> receipts = listService.getReceipts(customer.getId());

		assertEquals(1, receipts.size());
		assertEquals(Status.SUCCESS, receipts.get(0).paymentStatus());
		assertTrue(listService.getReceipts(otherCustomer.getId()).isEmpty());
	}

	private CheckoutRecord successfulCheckout(Customer checkoutCustomer, Product product, int quantity) {
		cartService.addProduct(checkoutCustomer.getId(), product.getId(), quantity);
		return checkoutService.checkout(checkoutCustomer.getId());
	}
}
