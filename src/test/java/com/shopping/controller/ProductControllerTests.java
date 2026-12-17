package com.shopping.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.shopping.entity.Clothing;
import com.shopping.entity.Electronics;
import com.shopping.entity.Product;
import com.shopping.service.ProductService;

@WebMvcTest(ProductController.class)
class ProductControllerTests {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ProductService productService;

	@Test
	void listsProductsAsJson() throws Exception {
		when(productService.getAllProducts())
				.thenReturn(List.of(electronics(1L, "Laptop")));

		mockMvc.perform(get("/api/products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].category").value("ELECTRONICS"))
				.andExpect(jsonPath("$[0].calculatedPrice").value(1389.98));
	}

	@Test
	void retrievesProductById() throws Exception {
		when(productService.findProductById(1L))
				.thenReturn(Optional.of(electronics(1L, "Laptop")));

		mockMvc.perform(get("/api/products/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.name").value("Laptop"));
	}

	@Test
	void returnsNotFoundForMissingProduct() throws Exception {
		when(productService.findProductById(999L)).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/products/999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void searchesByName() throws Exception {
		when(productService.searchProductsByName("jean"))
				.thenReturn(List.of(clothing(2L, "Jeans")));

		mockMvc.perform(get("/api/products/search").param("name", "jean"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].category").value("CLOTHING"))
				.andExpect(jsonPath("$[0].name").value("Jeans"));
	}

	@Test
	void createsElectronicsAndReturnsCreatedStatusAndLocation() throws Exception {
		when(productService.addProduct(any(Product.class)))
				.thenReturn(electronics(3L, "Laptop"));

		mockMvc.perform(post("/api/products/electronics")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Laptop",
								  "price": 1299.99,
								  "warrantyMonths": 24,
								  "warrantyCharge": 89.99
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(3))
				.andExpect(jsonPath("$.calculatedPrice").value(1389.98));
	}

	@Test
	void createsClothing() throws Exception {
		when(productService.addProduct(any(Product.class)))
				.thenReturn(clothing(4L, "Jeans"));

		mockMvc.perform(post("/api/products/clothing")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Jeans",
								  "price": 79.99,
								  "size": "32",
								  "color": "Blue",
								  "discountPercentage": 10
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.category").value("CLOTHING"))
				.andExpect(jsonPath("$.calculatedPrice").value(71.99));
	}

	@Test
	void rejectsInvalidRequestDataWithBadRequest() throws Exception {
		mockMvc.perform(post("/api/products/clothing")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Jeans",
								  "price": 79.99,
								  "size": "32",
								  "color": "Blue",
								  "discountPercentage": 101
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Request body is invalid"));
	}

	@Test
	void deletesProductAndReturnsNotFoundWhenMissing() throws Exception {
		when(productService.removeProductById(3L)).thenReturn(true);
		when(productService.removeProductById(999L)).thenReturn(false);

		mockMvc.perform(delete("/api/products/3"))
				.andExpect(status().isOk());
		mockMvc.perform(delete("/api/products/999"))
				.andExpect(status().isNotFound());
	}

	private Electronics electronics(Long id, String name) {
		return new Electronics(id, name, new BigDecimal("1299.99"), 24,
				new BigDecimal("89.99"));
	}

	private Clothing clothing(Long id, String name) {
		return new Clothing(id, name, new BigDecimal("79.99"), "32", "Blue",
				new BigDecimal("10"));
	}
}
