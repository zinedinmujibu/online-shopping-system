package com.shopping.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.shopping.entity.Clothing;
import com.shopping.entity.Electronics;
import com.shopping.entity.Product;

class ProductServiceTests {
	private ProductService productService;

	@BeforeEach
	void setUp() {
		productService = new ProductService();
	}

	@Test
	void addsElectronicsAndAssignsAnId() {
		Product saved = productService.addProduct(electronics(null, "Laptop", "1200.00", "50.00"));

		assertEquals(1L, saved.getId());
		assertEquals("Laptop", saved.getName());
		assertEquals(new BigDecimal("1250.00"), saved.calculatePrice());
	}

	@Test
	void addsClothingAndUsesItsOverriddenPriceCalculation() {
		Product saved = productService.addProduct(clothing(null, "Shirt", "50.00", "10"));

		assertEquals(1L, saved.getId());
		assertEquals(new BigDecimal("45.00"), saved.calculatePrice());
	}

	@Test
	void retrievesASeparateSnapshotOfAllProducts() {
		productService.addProduct(electronics(null, "Laptop", "1200.00", "50.00"));

		List<Product> products = productService.getAllProducts();
		assertThrows(UnsupportedOperationException.class, products::clear);

		assertEquals(1, productService.getAllProducts().size());
		assertNotSame(products, productService.getAllProducts());
	}

	@Test
	void searchesById() {
		Product saved = productService.addProduct(electronics(null, "Laptop", "1200.00", "50.00"));

		assertEquals("Laptop", productService.findProductById(saved.getId()).orElseThrow().getName());
		assertTrue(productService.findProductById(999L).isEmpty());
	}

	@Test
	void searchesByNameWithoutCaseSensitivity() {
		productService.addProduct(electronics(null, "Wireless Headphones", "100.00", "10.00"));
		productService.addProduct(clothing(null, "Jeans", "80.00", "5"));

		assertEquals(1, productService.searchProductsByName("HEAD").size());
		assertTrue(productService.searchProductsByName("missing").isEmpty());
	}

	@Test
	void removesProductsById() {
		Product saved = productService.addProduct(electronics(null, "Laptop", "1200.00", "50.00"));

		assertTrue(productService.removeProductById(saved.getId()));
		assertFalse(productService.removeProductById(saved.getId()));
		assertTrue(productService.getAllProducts().isEmpty());
	}

	@Test
	void rejectsDuplicateIdsAndAdvancesGeneratedIdsSafely() {
		productService.addProduct(electronics(7L, "Laptop", "1200.00", "50.00"));

		assertThrows(IllegalArgumentException.class,
				() -> productService.addProduct(clothing(7L, "Jeans", "80.00", "5")));
		assertEquals(8L, productService
				.addProduct(electronics(null, "Phone", "500.00", "20.00")).getId());
	}

	@Test
	void acceptsMaximumExplicitIdAndContinuesGeneratingPositiveIds() {
		Product maximumIdProduct = productService.addProduct(
				electronics(Long.MAX_VALUE, "Maximum ID", "10.00", "0.00"));

		assertEquals(Long.MAX_VALUE, maximumIdProduct.getId());

		Product generatedProduct = productService.addProduct(
				electronics(null, "Generated ID", "20.00", "0.00"));

		assertEquals(1L, generatedProduct.getId());
		assertTrue(generatedProduct.getId() > 0);
		assertEquals(2, productService.getAllProducts().size());
	}

	@Test
	void wrapsGeneratedIdAfterMaximumWithoutOverwritingExistingProducts() {
		productService.addProduct(electronics(Long.MAX_VALUE - 1, "Large ID", "10.00", "0.00"));
		Product maximumIdProduct = productService.addProduct(
				electronics(null, "Maximum ID", "20.00", "0.00"));

		assertEquals(Long.MAX_VALUE, maximumIdProduct.getId());

		Product wrappedProduct = productService.addProduct(
				electronics(null, "Wrapped ID", "30.00", "0.00"));

		assertEquals(1L, wrappedProduct.getId());
		assertEquals(3, productService.getAllProducts().size());
		assertEquals("Large ID", productService.findProductById(Long.MAX_VALUE - 1).orElseThrow().getName());
		assertEquals("Maximum ID", productService.findProductById(Long.MAX_VALUE).orElseThrow().getName());
	}

	@Test
	void rejectsDuplicateMaximumExplicitId() {
		productService.addProduct(electronics(Long.MAX_VALUE, "Maximum ID", "10.00", "0.00"));

		assertThrows(IllegalArgumentException.class,
				() -> productService.addProduct(clothing(Long.MAX_VALUE, "Duplicate", "20.00", "0")));
		assertEquals(1, productService.getAllProducts().size());
	}

	@Test
	void rejectsInvalidProductFieldsAndSearchInputs() {
		assertThrows(IllegalArgumentException.class,
				() -> new Electronics(null, " ", new BigDecimal("10.00"), 12,
						new BigDecimal("1.00")));
		assertThrows(IllegalArgumentException.class,
				() -> clothing(null, "Jeans", "80.00", "100.01"));
		assertThrows(IllegalArgumentException.class,
				() -> productService.searchProductsByName(" "));
		assertThrows(IllegalArgumentException.class,
				() -> productService.findProductById(0L));
	}

	@Test
	void calculatesFinalPriceThroughPolymorphicProductMethod() {
		Product electronics = productService.addProduct(
				electronics(null, "Laptop", "1200.00", "50.00"));
		Product clothing = productService.addProduct(
				clothing(null, "Jeans", "80.00", "25"));

		assertEquals(new BigDecimal("1250.00"),
				productService.calculateFinalPrice(electronics.getId()));
		assertEquals(new BigDecimal("60.00"),
				productService.calculateFinalPrice(clothing.getId()));
		assertThrows(ProductNotFoundException.class,
				() -> productService.calculateFinalPrice(999L));
	}

	@Test
	void doesNotExposeStoredMutableProductInstances() {
		Product saved = productService.addProduct(electronics(null, "Laptop", "1200.00", "50.00"));
		saved.setName("Changed outside service");
		saved.setId(50L);

		assertEquals(1L, productService.getAllProducts().get(0).getId());
		assertEquals("Laptop", productService.getAllProducts().get(0).getName());
	}

	private Electronics electronics(Long id, String name, String price, String warrantyCharge) {
		return new Electronics(id, name, new BigDecimal(price), 12,
				new BigDecimal(warrantyCharge));
	}

	private Clothing clothing(Long id, String name, String price, String discount) {
		return new Clothing(id, name, new BigDecimal(price), "M", "Blue",
				new BigDecimal(discount));
	}
}
