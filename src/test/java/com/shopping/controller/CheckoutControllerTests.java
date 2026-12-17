package com.shopping.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.Payment;
import com.shopping.service.CheckoutConflictException;
import com.shopping.service.CheckoutNotFoundException;
import com.shopping.service.CheckoutService;
import com.shopping.service.CustomerNotFoundException;

@WebMvcTest(CheckoutController.class)
class CheckoutControllerTests {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CheckoutService checkoutService;

	@Test
	void postsSuccessfulCheckout() throws Exception {
		when(checkoutService.checkout(1L)).thenReturn(checkout(1L, 1L, Payment.Status.SUCCESS));

		mockMvc.perform(post("/api/customers/1/checkout"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.checkoutId").value(1))
				.andExpect(jsonPath("$.paymentStatus").value("SUCCESS"))
				.andExpect(jsonPath("$.products[0].quantity").value(2))
				.andExpect(jsonPath("$.totalAmount").value(220.00));
	}

	@Test
	void returnsControlledConflictForSimulatedPaymentFailure() throws Exception {
		when(checkoutService.checkout(1L)).thenReturn(checkout(1L, 1L, Payment.Status.FAILED));

		mockMvc.perform(post("/api/customers/1/checkout"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.paymentStatus").value("FAILED"))
				.andExpect(jsonPath("$.totalAmount").value(220.00));
	}

	@Test
	void listsCustomerCheckouts() throws Exception {
		when(checkoutService.getCheckouts(1L))
				.thenReturn(List.of(checkout(1L, 1L, Payment.Status.SUCCESS)));

		mockMvc.perform(get("/api/customers/1/checkouts"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].checkoutId").value(1))
				.andExpect(jsonPath("$[0].products[0].name").value("Laptop"));
	}

	@Test
	void retrievesCheckoutAndMapsMissingResources() throws Exception {
		when(checkoutService.getCheckout(1L, 1L)).thenReturn(checkout(1L, 1L, Payment.Status.SUCCESS));
		when(checkoutService.getCheckout(1L, 99L))
				.thenThrow(new CheckoutNotFoundException(1L, 99L));
		when(checkoutService.getCheckouts(99L)).thenThrow(new CustomerNotFoundException(99L));
		when(checkoutService.checkout(2L))
				.thenThrow(new CheckoutConflictException("A checkout is already in progress"));
		when(checkoutService.checkout(3L))
				.thenThrow(new IllegalArgumentException("Cannot check out an empty cart"));
		when(checkoutService.checkout(99L)).thenThrow(new CustomerNotFoundException(99L));

		mockMvc.perform(get("/api/customers/1/checkouts/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.checkoutId").value(1));
		mockMvc.perform(get("/api/customers/1/checkouts/99"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/customers/99/checkouts"))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/customers/2/checkout"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409));
		mockMvc.perform(post("/api/customers/3/checkout"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
		mockMvc.perform(post("/api/customers/99/checkout"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
		mockMvc.perform(get("/api/customers/0/checkouts"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	private CheckoutRecord checkout(Long checkoutId, Long customerId, Payment.Status status) {
		return new CheckoutRecord(checkoutId, customerId,
				List.of(new CheckoutRecord.PurchasedProduct(1L, "Laptop", 2,
						new BigDecimal("110.00"), new BigDecimal("220.00"))),
				new BigDecimal("220.00"), status, Instant.parse("2026-12-17T00:00:00Z"));
	}
}
