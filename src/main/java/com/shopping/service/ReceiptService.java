package com.shopping.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.CheckoutRecord.PurchasedProduct;
import com.shopping.entity.Customer;
import com.shopping.entity.Payment;
import com.shopping.entity.PurchaseReceipt;
import com.shopping.entity.PurchaseReceipt.ReceiptProduct;

@Service
public class ReceiptService {
	private static final String RECEIPT_NUMBER_PREFIX = "RCP-";
	private static final int RECEIPT_NUMBER_WIDTH = 8;

	private final CheckoutService checkoutService;
	private final CustomerService customerService;
	private final Map<Long, Map<Long, PurchaseReceipt>> receiptsByCustomer = new HashMap<>();
	private long nextReceiptNumber = 1;

	public ReceiptService(CheckoutService checkoutService, CustomerService customerService) {
		this.checkoutService = checkoutService;
		this.customerService = customerService;
	}

	public synchronized PurchaseReceipt getReceipt(Long customerId, Long checkoutId) {
		CheckoutRecord checkout = checkoutService.getCheckout(customerId, checkoutId);
		if (checkout.paymentStatus() != Payment.Status.SUCCESS) {
			throw new CheckoutConflictException("Receipts are only available for successful checkouts");
		}
		Map<Long, PurchaseReceipt> customerReceipts = receiptsByCustomer.computeIfAbsent(
				customerId, ignored -> new HashMap<>());
		return customerReceipts.computeIfAbsent(checkoutId, ignored -> createReceipt(checkout));
	}

	public synchronized List<PurchaseReceipt> getReceipts(Long customerId) {
		List<CheckoutRecord> checkouts = checkoutService.getCheckouts(customerId);
		List<PurchaseReceipt> receipts = new ArrayList<>();
		for (CheckoutRecord checkout : checkouts) {
			if (checkout.paymentStatus() == Payment.Status.SUCCESS) {
				receipts.add(getReceipt(customerId, checkout.checkoutId()));
			}
		}
		return List.copyOf(receipts);
	}

	private PurchaseReceipt createReceipt(CheckoutRecord checkout) {
		Customer customer = customerService.findCustomerById(checkout.customerId())
				.orElseThrow(() -> new CustomerNotFoundException(checkout.customerId()));
		List<ReceiptProduct> products = checkout.products().stream()
				.map(this::toReceiptProduct)
				.toList();
		return new PurchaseReceipt(nextReceiptNumber(), checkout.checkoutId(), checkout.customerId(),
				customer.getFullName(), customer.getEmail(), checkout.timestamp(), products,
				checkout.totalAmount(), checkout.paymentStatus());
	}

	private ReceiptProduct toReceiptProduct(PurchasedProduct product) {
		return new ReceiptProduct(product.productId(), product.name(), product.quantity(),
				product.unitPrice(), product.subtotal());
	}

	private String nextReceiptNumber() {
		if (nextReceiptNumber <= 0) {
			throw new CheckoutConflictException("No more receipt numbers are available");
		}
		long receiptSequence = nextReceiptNumber;
		nextReceiptNumber = receiptSequence == Long.MAX_VALUE ? 0 : receiptSequence + 1;
		return RECEIPT_NUMBER_PREFIX
				+ String.format(Locale.ROOT, "%0" + RECEIPT_NUMBER_WIDTH + "d", receiptSequence);
	}
}
