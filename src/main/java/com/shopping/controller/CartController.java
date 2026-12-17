package com.shopping.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopping.controller.dto.CartItemRequest;
import com.shopping.controller.dto.CartQuantityRequest;
import com.shopping.controller.dto.CartResponse;
import com.shopping.service.CartService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@Validated
@RestController
@RequestMapping("/api/customers/{customerId}/cart")
public class CartController {
	private final CartService cartService;

	public CartController(CartService cartService) {
		this.cartService = cartService;
	}

	@GetMapping
	public CartResponse getCart(@PathVariable @Positive Long customerId) {
		return CartResponse.from(customerId, cartService.getCart(customerId));
	}

	@PostMapping("/items")
	public ResponseEntity<CartResponse> addProduct(
			@PathVariable @Positive Long customerId,
			@RequestBody @Valid CartItemRequest request) {
		CartResponse cart = CartResponse.from(customerId,
				cartService.addProduct(customerId, request.productId(), request.quantity()));
		return ResponseEntity.status(HttpStatus.CREATED).body(cart);
	}

	@PutMapping("/items/{productId}")
	public CartResponse updateQuantity(
			@PathVariable @Positive Long customerId,
			@PathVariable @Positive Long productId,
			@RequestBody @Valid CartQuantityRequest request) {
		return CartResponse.from(customerId,
				cartService.updateQuantity(customerId, productId, request.quantity()));
	}

	@DeleteMapping("/items/{productId}")
	public CartResponse removeProduct(
			@PathVariable @Positive Long customerId,
			@PathVariable @Positive Long productId) {
		return CartResponse.from(customerId, cartService.removeProduct(customerId, productId));
	}

	@DeleteMapping
	public CartResponse clearCart(@PathVariable @Positive Long customerId) {
		return CartResponse.from(customerId, cartService.clearCart(customerId));
	}
}
