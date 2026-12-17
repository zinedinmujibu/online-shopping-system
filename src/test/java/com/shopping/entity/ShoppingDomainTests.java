package com.shopping.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

class ShoppingDomainTests {

	@Test
	void electronicsPriceIncludesWarrantyCharge() {
		Electronics product = electronics("99.99", "10.005");

		assertEquals(new BigDecimal("110.00"), product.calculatePrice());
	}

	@Test
	void clothingPriceAppliesPercentageDiscountWithHalfUpRounding() {
		Clothing product = clothing("19.99", "10");

		assertEquals(new BigDecimal("17.99"), product.calculatePrice());
	}

	@Test
	void productIsAnAbstractSuperclassOfBothProductTypes() {
		assertEquals(Product.class, Electronics.class.getSuperclass());
		assertEquals(Product.class, Clothing.class.getSuperclass());
	}

	@Test
	void overriddenPriceCalculationUsesRuntimePolymorphism() {
		List<Product> products = List.of(
				electronics("100.00", "12.00"),
				clothing("100.00", "25"));

		assertEquals(new BigDecimal("112.00"), products.get(0).calculatePrice());
		assertEquals(new BigDecimal("75.00"), products.get(1).calculatePrice());
	}

	@Test
	void shoppingCartAddsProductAndDefaultsQuantityToOne() {
		ShoppingCart cart = new ShoppingCart();
		Product product = electronics("20.00", "0.00");

		cart.addProduct(product);

		assertEquals(1, cart.viewSelectedProducts().size());
		assertEquals(product, cart.viewSelectedProducts().get(0).getProduct());
		assertEquals(1, cart.viewSelectedProducts().get(0).getQuantity());
	}

	@Test
	void shoppingCartRemovesSelectedProduct() {
		ShoppingCart cart = new ShoppingCart();
		Product product = electronics("20.00", "0.00");
		cart.addProduct(product);

		assertTrue(cart.removeProduct(product));
		assertTrue(cart.viewSelectedProducts().isEmpty());
		assertFalse(cart.removeProduct(product));
	}

	@Test
	void shoppingCartTotalUsesEachProductPolymorphicPriceAndQuantity() {
		ShoppingCart cart = new ShoppingCart();
		cart.addProduct(electronics("100.00", "10.00"), 2);
		cart.addProduct(clothing("50.00", "20"), 3);

		assertEquals(new BigDecimal("340.00"), cart.calculateTotalPrice());
	}

	@Test
	void cartRejectsInvalidQuantitiesAndNullProducts() {
		ShoppingCart cart = new ShoppingCart();

		assertThrows(IllegalArgumentException.class,
				() -> cart.addProduct(electronics("10.00", "0.00"), 0));
		assertThrows(IllegalArgumentException.class,
				() -> cart.addProduct(electronics("10.00", "0.00"), -1));
		assertThrows(NullPointerException.class, () -> cart.addProduct(null, 1));
	}

	@Test
	void clothingRejectsDiscountOutsideZeroToOneHundred() {
		assertThrows(IllegalArgumentException.class,
				() -> clothing("100.00", "-0.01"));
		assertThrows(IllegalArgumentException.class,
				() -> clothing("100.00", "100.01"));
		assertEquals(new BigDecimal("0.00"), clothing("100.00", "100").calculatePrice());
	}

	@Test
	void simulatedPaymentReturnsClearSuccessOrFailureStatus() {
		Payment payment = new Payment();

		assertEquals(Payment.Status.SUCCESS, payment.processPayment(new BigDecimal("12.50")));
		assertEquals(Payment.Status.FAILED, payment.processPayment(BigDecimal.ZERO));
		assertEquals(Payment.Status.FAILED, payment.processPayment(new BigDecimal("-1.00")));
		assertEquals(Payment.Status.FAILED, payment.processPayment(null));
	}

	@Test
	void cartCanBeClearedAndItsProductViewCannotBeModified() {
		ShoppingCart cart = new ShoppingCart();
		cart.addProduct(electronics("10.00", "0.00"));
		List<CartItem> selected = cart.viewSelectedProducts();

		assertThrows(UnsupportedOperationException.class, selected::clear);
		cart.clear();

		assertTrue(cart.viewSelectedProducts().isEmpty());
		assertEquals(new BigDecimal("0.00"), cart.calculateTotalPrice());
	}

	@Test
	void customerValidatesAndEncapsulatesItsFields() {
		Customer customer = new Customer(1L, "  Alex Student  ", " alex@example.com ", "555-0100");

		assertEquals("Alex Student", customer.getFullName());
		assertEquals("alex@example.com", customer.getEmail());
		assertEquals("555-0100", customer.getPhoneNumber());
		assertNotNull(customer.getId());
		assertThrows(IllegalArgumentException.class, () -> customer.setEmail("invalid"));
		assertThrows(IllegalArgumentException.class, () -> customer.setFullName("  "));
	}

	private Electronics electronics(String price, String warrantyCharge) {
		return new Electronics(1L, "Laptop", new BigDecimal(price), 12,
				new BigDecimal(warrantyCharge));
	}

	private Clothing clothing(String price, String discount) {
		return new Clothing(2L, "T-Shirt", new BigDecimal(price), "M", "Blue",
				new BigDecimal(discount));
	}
}
