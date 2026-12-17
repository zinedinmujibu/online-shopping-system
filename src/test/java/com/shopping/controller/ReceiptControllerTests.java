package com.shopping.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

import com.shopping.entity.Payment;
import com.shopping.entity.PurchaseReceipt;
import com.shopping.entity.PurchaseReceipt.ReceiptProduct;
import com.shopping.service.CheckoutConflictException;
import com.shopping.service.CheckoutNotFoundException;
import com.shopping.service.CustomerNotFoundException;
import com.shopping.service.ReceiptService;

@WebMvcTest(ReceiptController.class)
class ReceiptControllerTests {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ReceiptService receiptService;

	@Test
	void retrievesReceiptWithCustomerAndProductInformation() throws Exception {
		when(receiptService.getReceipt(1L, 5L)).thenReturn(receipt("RCP-00000001", 5L, 1L));

		mockMvc.perform(get("/api/customers/1/checkouts/5/receipt"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.receiptNumber").value("RCP-00000001"))
				.andExpect(jsonPath("$.customerName").value("Alex Morgan"))
				.andExpect(jsonPath("$.customerEmail").value("alex@example.com"))
				.andExpect(jsonPath("$.products[0].productId").value(7))
				.andExpect(jsonPath("$.products[0].quantity").value(2))
				.andExpect(jsonPath("$.products[0].unitPrice").value(110.00))
				.andExpect(jsonPath("$.products[0].subtotal").value(220.00))
				.andExpect(jsonPath("$.grandTotal").value(220.00))
				.andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));
	}

	@Test
	void listsReceiptsForCustomer() throws Exception {
		when(receiptService.getReceipts(1L))
				.thenReturn(List.of(receipt("RCP-00000001", 5L, 1L)));

		mockMvc.perform(get("/api/customers/1/receipts"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].receiptNumber").value("RCP-00000001"))
				.andExpect(jsonPath("$[0].checkoutId").value(5));
	}

	@Test
	void mapsMissingResourcesFailedPaymentsAndInvalidIds() throws Exception {
		when(receiptService.getReceipt(1L, 99L))
				.thenThrow(new CheckoutNotFoundException(1L, 99L));
		when(receiptService.getReceipt(2L, 5L))
				.thenThrow(new CheckoutNotFoundException(2L, 5L));
		when(receiptService.getReceipt(3L, 5L))
				.thenThrow(new CheckoutConflictException("Receipts are only available for successful checkouts"));
		when(receiptService.getReceipts(99L)).thenThrow(new CustomerNotFoundException(99L));

		mockMvc.perform(get("/api/customers/1/checkouts/99/receipt"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
		mockMvc.perform(get("/api/customers/2/checkouts/5/receipt"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/customers/3/checkouts/5/receipt"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409));
		mockMvc.perform(get("/api/customers/99/receipts"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/customers/0/receipts"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
		mockMvc.perform(get("/api/customers/1/checkouts/0/receipt"))
				.andExpect(status().isBadRequest());
	}

	private PurchaseReceipt receipt(String receiptNumber, Long checkoutId, Long customerId) {
		return new PurchaseReceipt(receiptNumber, checkoutId, customerId, "Alex Morgan", "alex@example.com",
				Instant.parse("2026-12-17T00:00:00Z"),
				List.of(new ReceiptProduct(7L, "Laptop", 2,
						new BigDecimal("110.00"), new BigDecimal("220.00"))),
				new BigDecimal("220.00"), Payment.Status.SUCCESS);
	}
}
