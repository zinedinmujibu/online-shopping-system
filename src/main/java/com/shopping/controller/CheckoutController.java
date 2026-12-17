package com.shopping.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopping.controller.dto.CheckoutResponse;
import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.Payment;
import com.shopping.service.CheckoutService;

import jakarta.validation.constraints.Positive;

@Validated
@RestController
@RequestMapping("/api/customers/{customerId}")
public class CheckoutController {
	private final CheckoutService checkoutService;

	public CheckoutController(CheckoutService checkoutService) {
		this.checkoutService = checkoutService;
	}

	@PostMapping("/checkout")
	public ResponseEntity<CheckoutResponse> checkout(@PathVariable @Positive Long customerId) {
		CheckoutRecord checkout = checkoutService.checkout(customerId);
		CheckoutResponse response = CheckoutResponse.from(checkout);
		HttpStatus status = checkout.paymentStatus() == Payment.Status.SUCCESS
				? HttpStatus.OK
				: HttpStatus.CONFLICT;
		return ResponseEntity.status(status).body(response);
	}

	@GetMapping("/checkouts")
	public List<CheckoutResponse> getCheckouts(@PathVariable @Positive Long customerId) {
		return checkoutService.getCheckouts(customerId).stream()
				.map(CheckoutResponse::from)
				.toList();
	}

	@GetMapping("/checkouts/{checkoutId}")
	public CheckoutResponse getCheckout(
			@PathVariable @Positive Long customerId,
			@PathVariable @Positive Long checkoutId) {
		return CheckoutResponse.from(checkoutService.getCheckout(customerId, checkoutId));
	}
}
