package com.shopping.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopping.controller.dto.ReceiptResponse;
import com.shopping.service.ReceiptService;

import jakarta.validation.constraints.Positive;

@Validated
@RestController
@RequestMapping("/api/customers/{customerId}")
public class ReceiptController {
	private final ReceiptService receiptService;

	public ReceiptController(ReceiptService receiptService) {
		this.receiptService = receiptService;
	}

	@GetMapping("/checkouts/{checkoutId}/receipt")
	public ReceiptResponse getReceipt(
			@PathVariable @Positive Long customerId,
			@PathVariable @Positive Long checkoutId) {
		return ReceiptResponse.from(receiptService.getReceipt(customerId, checkoutId));
	}

	@GetMapping("/receipts")
	public List<ReceiptResponse> getReceipts(@PathVariable @Positive Long customerId) {
		return receiptService.getReceipts(customerId).stream()
				.map(ReceiptResponse::from)
				.toList();
	}
}
