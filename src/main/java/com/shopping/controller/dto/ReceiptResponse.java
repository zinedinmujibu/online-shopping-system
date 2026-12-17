package com.shopping.controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.shopping.entity.Payment;
import com.shopping.entity.PurchaseReceipt;

public record ReceiptResponse(
		String receiptNumber,
		Long checkoutId,
		Long customerId,
		String customerName,
		String customerEmail,
		Instant purchaseDateTime,
		List<ReceiptProductResponse> products,
		BigDecimal grandTotal,
		Payment.Status paymentStatus) {

	public ReceiptResponse {
		products = List.copyOf(products);
	}

	public static ReceiptResponse from(PurchaseReceipt receipt) {
		List<ReceiptProductResponse> products = receipt.products().stream()
				.map(product -> new ReceiptProductResponse(product.productId(), product.name(),
						product.quantity(), product.unitPrice(), product.subtotal()))
				.toList();
		return new ReceiptResponse(receipt.receiptNumber(), receipt.checkoutId(), receipt.customerId(),
				receipt.customerName(), receipt.customerEmail(), receipt.purchaseDateTime(),
				products, receipt.grandTotal(), receipt.paymentStatus());
	}

	public record ReceiptProductResponse(
			Long productId,
			String name,
			int quantity,
			BigDecimal unitPrice,
			BigDecimal subtotal) {
	}
}
