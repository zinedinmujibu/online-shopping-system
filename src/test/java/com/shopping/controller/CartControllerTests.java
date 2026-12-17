package com.shopping.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.shopping.entity.Clothing;
import com.shopping.entity.Electronics;
import com.shopping.entity.ShoppingCart;
import com.shopping.service.CartItemNotFoundException;
import com.shopping.service.CartService;
import com.shopping.service.CustomerNotFoundException;
import com.shopping.service.ProductNotFoundException;

@WebMvcTest(CartController.class)
class CartControllerTests {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CartService cartService;

	@Test
	void getsEmptyCart() throws Exception {
		when(cartService.getCart(1L)).thenReturn(new ShoppingCart());

		mockMvc.perform(get("/api/customers/1/cart"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.customerId").value(1))
				.andExpect(jsonPath("$.items").isEmpty())
				.andExpect(jsonPath("$.total").value(0.00));
	}

	@Test
	void addsProductAndReturnsCreatedCartWithCalculatedSubtotal() throws Exception {
		ShoppingCart cart = new ShoppingCart();
		cart.addProduct(new Electronics(1L, "Laptop", new BigDecimal("100.00"), 12,
				new BigDecimal("10.00")), 2);
		when(cartService.addProduct(1L, 1L, 2)).thenReturn(cart);

		mockMvc.perform(post("/api/customers/1/cart/items")
						.contentType("application/json")
						.content("""
								{"productId":1,"quantity":2}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.items[0].productId").value(1))
				.andExpect(jsonPath("$.items[0].quantity").value(2))
				.andExpect(jsonPath("$.items[0].unitPrice").value(110.00))
				.andExpect(jsonPath("$.items[0].subtotal").value(220.00))
				.andExpect(jsonPath("$.total").value(220.00));
	}

	@Test
	void updatesCartItemQuantity() throws Exception {
		ShoppingCart cart = new ShoppingCart();
		cart.addProduct(new Clothing(2L, "T-Shirt", new BigDecimal("50.00"), "M", "Blue",
				new BigDecimal("10")), 3);
		when(cartService.updateQuantity(1L, 2L, 3)).thenReturn(cart);

		mockMvc.perform(put("/api/customers/1/cart/items/2")
						.contentType("application/json")
						.content("""
										{"quantity":3}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].quantity").value(3))
				.andExpect(jsonPath("$.total").value(135.00));
	}

	@Test
	void removesCartItem() throws Exception {
		when(cartService.removeProduct(1L, 2L)).thenReturn(new ShoppingCart());

		mockMvc.perform(delete("/api/customers/1/cart/items/2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items").isEmpty());
	}

	@Test
	void clearsCart() throws Exception {
		when(cartService.clearCart(1L)).thenReturn(new ShoppingCart());

		mockMvc.perform(delete("/api/customers/1/cart"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items").isEmpty())
				.andExpect(jsonPath("$.total").value(0.00));
	}

	@Test
	void returnsBadRequestForInvalidCustomerProductIdsOrQuantity() throws Exception {
		mockMvc.perform(get("/api/customers/0/cart"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
		mockMvc.perform(post("/api/customers/1/cart/items")
						.contentType("application/json")
						.content("""
								{"productId":1,"quantity":0}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
		mockMvc.perform(post("/api/customers/1/cart/items")
						.contentType("application/json")
						.content("""
								{"productId":0,"quantity":1}
								"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void mapsMissingCustomerProductAndCartItemToNotFound() throws Exception {
		when(cartService.getCart(99L)).thenThrow(new CustomerNotFoundException(99L));
		when(cartService.addProduct(1L, 99L, 1)).thenThrow(new ProductNotFoundException(99L));
		when(cartService.updateQuantity(1L, 2L, 1)).thenThrow(new CartItemNotFoundException(1L, 2L));

		mockMvc.perform(get("/api/customers/99/cart"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
		mockMvc.perform(post("/api/customers/1/cart/items")
						.contentType("application/json")
						.content("""
								{"productId":99,"quantity":1}
								"""))
				.andExpect(status().isNotFound());
		mockMvc.perform(put("/api/customers/1/cart/items/2")
						.contentType("application/json")
						.content("""
										{"quantity":1}
								"""))
				.andExpect(status().isNotFound());
	}
}
