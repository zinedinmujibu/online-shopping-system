package com.shopping.controller;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.Clothing;
import com.shopping.entity.Customer;
import com.shopping.entity.Electronics;
import com.shopping.entity.Payment;
import com.shopping.entity.Product;
import com.shopping.entity.PurchaseReceipt;
import com.shopping.entity.ShoppingCart;
import com.shopping.service.CartService;
import com.shopping.service.CheckoutService;
import com.shopping.service.CustomerService;
import com.shopping.service.ProductService;
import com.shopping.service.ReceiptService;

@WebMvcTest(ShopWebController.class)
class ShopWebControllerTests {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ProductService productService;

	@MockitoBean
	private CustomerService customerService;

	@MockitoBean
	private CartService cartService;

	@MockitoBean
	private CheckoutService checkoutService;

	@MockitoBean
	private ReceiptService receiptService;

	private Customer customer;
	private Product laptop;
	private Product shirt;

	@BeforeEach
	void setUp() {
		customer = new Customer(1L, "Alex Morgan", "alex@example.com", "+15551230001");
		laptop = new Electronics(1L, "Laptop", new BigDecimal("100.00"), 12, new BigDecimal("10.00"));
		shirt = new Clothing(2L, "T-Shirt", new BigDecimal("50.00"), "M", "Navy", new BigDecimal("10"));
		when(customerService.findCustomerById(1L)).thenReturn(Optional.of(customer));
		when(productService.getAllProducts()).thenReturn(List.of(laptop, shirt));
	}

	@Test
	void rendersHomeAndFilteredCatalogWithPolymorphicPrices() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("home"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Make room for")));

		mockMvc.perform(get("/shop").param("q", "lap").param("category", "ELECTRONICS"))
				.andExpect(status().isOk())
				.andExpect(view().name("shop"))
				.andExpect(model().attribute("products", org.hamcrest.Matchers.hasSize(1)))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Laptop")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("110.00")));
	}

	@Test
	void rendersProductDetailsWithCategoryInformation() throws Exception {
		when(productService.findProductById(1L)).thenReturn(Optional.of(laptop));

		mockMvc.perform(get("/shop/products/1"))
				.andExpect(status().isOk())
				.andExpect(view().name("product-details"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("12 months")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("110.00")));
	}

	@Test
	void rendersDemoCustomerSelectionAndStoresSelectedCustomerInSession() throws Exception {
		when(customerService.getAllCustomers()).thenReturn(List.of(customer));
		mockMvc.perform(get("/customers/select"))
				.andExpect(status().isOk())
				.andExpect(view().name("customer-select"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("not secure authentication")));

		mockMvc.perform(post("/customers/select").param("customerId", "1"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/shop"))
				.andExpect(flash().attribute("successMessage", "Demo customer selected."))
				.andExpect(request -> org.junit.jupiter.api.Assertions.assertEquals(1L,
						request.getRequest().getSession().getAttribute("demoCustomerId")));
	}

	@Test
	void redirectsCartAndCheckoutToCustomerSelectionUntilDemoCustomerIsSelected() throws Exception {
		mockMvc.perform(get("/cart"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/customers/select"));
		mockMvc.perform(get("/checkout"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/customers/select"));
	}

	@Test
	void rendersCartAndCheckoutForSelectedCustomer() throws Exception {
		MockHttpSession session = selectedCustomerSession();
		ShoppingCart cart = new ShoppingCart();
		cart.addProduct(laptop, 2);
		when(cartService.getCart(1L)).thenReturn(cart);

		mockMvc.perform(get("/cart").session(session))
				.andExpect(status().isOk())
				.andExpect(view().name("cart"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Alex Morgan")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("220.00")));
		mockMvc.perform(get("/checkout").session(session))
				.andExpect(status().isOk())
				.andExpect(view().name("checkout"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Simulated payment")));
	}

	@Test
	void completesCheckoutAndRedirectsToReceipt() throws Exception {
		when(checkoutService.checkout(1L)).thenReturn(new CheckoutRecord(9L, 1L,
				List.of(new CheckoutRecord.PurchasedProduct(1L, "Laptop", 1,
						new BigDecimal("110.00"), new BigDecimal("110.00"))),
				new BigDecimal("110.00"), Payment.Status.SUCCESS, Instant.parse("2026-12-17T00:00:00Z")));

		mockMvc.perform(post("/checkout").session(selectedCustomerSession()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/receipts/9"))
				.andExpect(flash().attribute("successMessage", "Purchase completed successfully."));
	}

	@Test
	void cartFormsReuseCartServiceForAddUpdateRemoveAndClear() throws Exception {
		MockHttpSession session = selectedCustomerSession();
		ShoppingCart cart = new ShoppingCart();
		cart.addProduct(laptop, 2);
		when(cartService.addProduct(1L, 1L, 2)).thenReturn(cart);
		when(cartService.updateQuantity(1L, 1L, 3)).thenReturn(cart);
		when(cartService.removeProduct(1L, 1L)).thenReturn(new ShoppingCart());
		when(cartService.clearCart(1L)).thenReturn(new ShoppingCart());

		mockMvc.perform(post("/cart/items").session(session)
						.param("productId", "1").param("quantity", "2"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"))
				.andExpect(flash().attribute("successMessage", "Product added to your cart."));
		mockMvc.perform(post("/cart/items/1/update").session(session).param("quantity", "3"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));
		mockMvc.perform(post("/cart/items/1/remove").session(session))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));
		mockMvc.perform(post("/cart/clear").session(session))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));

		verify(cartService).addProduct(1L, 1L, 2);
		verify(cartService).updateQuantity(1L, 1L, 3);
		verify(cartService).removeProduct(1L, 1L);
		verify(cartService).clearCart(1L);
	}

	@Test
	void handlesFailedCheckoutWithoutShowingReceipt() throws Exception {
		when(checkoutService.checkout(1L)).thenReturn(new CheckoutRecord(10L, 1L,
				List.of(new CheckoutRecord.PurchasedProduct(1L, "Laptop", 1,
						new BigDecimal("110.00"), new BigDecimal("110.00"))),
				new BigDecimal("110.00"), Payment.Status.FAILED, Instant.parse("2026-12-17T00:00:00Z")));

		mockMvc.perform(post("/checkout").session(selectedCustomerSession()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/checkout"))
				.andExpect(flash().attribute("errorMessage",
						"Simulated payment was not successful. Your cart has been preserved."));
	}

	@Test
	void addsProductsThroughAdminFormsAndRendersUserFriendlyNotFoundPage() throws Exception {
		mockMvc.perform(post("/admin/products/clothing")
						.param("name", "Sweater")
						.param("price", "80.00")
						.param("size", "M")
						.param("color", "Green")
						.param("discountPercentage", "10"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/products"))
				.andExpect(flash().attribute("successMessage", "Clothing product added."));
		verify(productService).addProduct(any(Clothing.class));

		when(productService.findProductById(999L)).thenReturn(Optional.empty());
		mockMvc.perform(get("/shop/products/999"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("We couldn't complete")));
	}

	@Test
	void rendersReceiptAndPrintAction() throws Exception {
		when(receiptService.getReceipt(1L, 9L)).thenReturn(new PurchaseReceipt(
				"RCP-00000001", 9L, 1L, customer.getFullName(), customer.getEmail(),
				Instant.parse("2026-12-17T00:00:00Z"),
				List.of(new PurchaseReceipt.ReceiptProduct(1L, "Laptop", 1,
						new BigDecimal("110.00"), new BigDecimal("110.00"))),
				new BigDecimal("110.00"), Payment.Status.SUCCESS));

		mockMvc.perform(get("/receipts/9").session(selectedCustomerSession()))
				.andExpect(status().isOk())
				.andExpect(view().name("receipt"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Print receipt")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("RCP-00000001")));
	}

	@Test
	void rendersAdminToolsAndValidatesProductForms() throws Exception {
		mockMvc.perform(get("/admin/products"))
				.andExpect(status().isOk())
				.andExpect(view().name("admin-products"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Unprotected demo page")));
		mockMvc.perform(post("/admin/products/electronics")
						.param("name", "")
						.param("price", "-1")
						.param("warrantyMonths", "-1")
						.param("warrantyCharge", "-5"))
				.andExpect(status().isOk())
				.andExpect(view().name("admin-products"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Product name is required.")));
		mockMvc.perform(post("/admin/products/clothing")
						.param("name", "Shirt")
						.param("price", "25")
						.param("size", "M")
						.param("color", "Blue")
						.param("discountPercentage", "150"))
				.andExpect(status().isOk())
				.andExpect(view().name("admin-products"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Discount cannot exceed 100%.")));
	}

	private MockHttpSession selectedCustomerSession() {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute("demoCustomerId", 1L);
		return session;
	}
}
