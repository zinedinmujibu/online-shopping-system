package com.shopping.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.shopping.entity.Customer;

class CustomerServiceTests {
	private CustomerService customerService;

	@BeforeEach
	void setUp() {
		customerService = new CustomerService();
	}

	@Test
	void registersCustomersAndAssignsUniquePositiveIds() {
		Customer first = customerService.registerCustomer(customer(null, "Alex Student", "alex@example.com"));
		Customer second = customerService.registerCustomer(customer(null, "Jordan Student", "jordan@example.com"));

		assertEquals(1L, first.getId());
		assertEquals(2L, second.getId());
		assertTrue(first.getId() > 0);
		assertTrue(second.getId() > 0);
	}

	@Test
	void registersCustomerWithExplicitIdAndContinuesWithNextId() {
		Customer explicit = customerService.registerCustomer(customer(7L, "Alex Student", "alex@example.com"));
		Customer generated = customerService.registerCustomer(customer(null, "Jordan Student", "jordan@example.com"));

		assertEquals(7L, explicit.getId());
		assertEquals(8L, generated.getId());
	}

	@Test
	void acceptsMaximumExplicitIdAndWrapsGeneratedIdWithoutOverwriting() {
		Customer maximum = customerService.registerCustomer(
				customer(Long.MAX_VALUE, "Maximum Customer", "maximum@example.com"));

		Customer generated = customerService.registerCustomer(
				customer(null, "Generated Customer", "generated@example.com"));

		assertEquals(Long.MAX_VALUE, maximum.getId());
		assertEquals(1L, generated.getId());
		assertEquals(2, customerService.getAllCustomers().size());
		assertEquals("Maximum Customer",
				customerService.findCustomerById(Long.MAX_VALUE).orElseThrow().getFullName());
	}

	@Test
	void preventsDuplicateCustomerIds() {
		customerService.registerCustomer(customer(10L, "Alex Student", "alex@example.com"));

		assertThrows(IllegalArgumentException.class,
				() -> customerService.registerCustomer(customer(10L, "Jordan Student", "jordan@example.com")));
		assertEquals(1, customerService.getAllCustomers().size());
	}

	@Test
	void preventsDuplicateEmailsRegardlessOfCaseOrWhitespace() {
		customerService.registerCustomer(customer(null, "Alex Student", "alex@example.com"));

		assertThrows(IllegalArgumentException.class,
				() -> customerService.registerCustomer(customer(null, "Jordan Student", " ALEX@EXAMPLE.COM ")));
		assertEquals(1, customerService.getAllCustomers().size());
	}

	@Test
	void retrievesCustomerSnapshotsAndFindsByIdAndEmail() {
		Customer registered = customerService.registerCustomer(
				customer(null, "Alex Student", "alex@example.com"));

		assertEquals("Alex Student",
				customerService.findCustomerById(registered.getId()).orElseThrow().getFullName());
		assertEquals(registered.getId(),
				customerService.findCustomerByEmail(" ALEX@example.com ").orElseThrow().getId());
		assertTrue(customerService.findCustomerById(999L).isEmpty());
		assertTrue(customerService.findCustomerByEmail("missing@example.com").isEmpty());

		List<Customer> customers = customerService.getAllCustomers();
		assertThrows(UnsupportedOperationException.class, customers::clear);
		assertEquals(1, customerService.getAllCustomers().size());
		assertNotSame(registered, customerService.findCustomerById(registered.getId()).orElseThrow());
	}

	@Test
	void updatesCustomerInformationAndAllowsKeepingItsOwnEmail() {
		Customer registered = customerService.registerCustomer(
				customer(null, "Alex Student", "alex@example.com"));
		Customer update = customer(500L, "Alex Updated", "ALEX@example.com", "555-0101");

		Customer updated = customerService.updateCustomerInformation(registered.getId(), update);

		assertEquals(registered.getId(), updated.getId());
		assertEquals("Alex Updated", updated.getFullName());
		assertEquals("ALEX@example.com", updated.getEmail());
		assertEquals("555-0101", updated.getPhoneNumber());
		assertEquals("Alex Updated",
				customerService.findCustomerById(registered.getId()).orElseThrow().getFullName());
	}

	@Test
	void rejectsUpdatingToAnotherCustomersEmailWithoutChangingStoredCustomer() {
		Customer first = customerService.registerCustomer(
				customer(null, "Alex Student", "alex@example.com"));
		customerService.registerCustomer(customer(null, "Jordan Student", "jordan@example.com"));

		assertThrows(IllegalArgumentException.class,
				() -> customerService.updateCustomerInformation(first.getId(),
						customer(null, "Alex Updated", "JORDAN@example.com")));
		assertEquals("Alex Student",
				customerService.findCustomerById(first.getId()).orElseThrow().getFullName());
	}

	@Test
	void throwsWhenUpdatingMissingCustomer() {
		assertThrows(CustomerNotFoundException.class,
				() -> customerService.updateCustomerInformation(999L,
						customer(null, "Alex Student", "alex@example.com")));
	}

	@Test
	void removesCustomerById() {
		Customer registered = customerService.registerCustomer(
				customer(null, "Alex Student", "alex@example.com"));

		assertTrue(customerService.removeCustomerById(registered.getId()));
		assertFalse(customerService.removeCustomerById(registered.getId()));
		assertTrue(customerService.getAllCustomers().isEmpty());
	}

	@Test
	void rejectsInvalidCustomersAndLookupInputs() {
		assertThrows(NullPointerException.class, () -> customerService.registerCustomer(null));
		assertThrows(IllegalArgumentException.class,
				() -> customerService.registerCustomer(customer(0L, "Alex Student", "alex@example.com")));
		assertThrows(IllegalArgumentException.class,
				() -> customerService.registerCustomer(customer(null, "Alex Student", "not-an-email")));
		assertThrows(IllegalArgumentException.class,
				() -> customerService.findCustomerByEmail("not-an-email"));
		assertThrows(IllegalArgumentException.class, () -> customerService.findCustomerById(0L));
		assertThrows(IllegalArgumentException.class, () -> customerService.removeCustomerById(-1L));
	}

	private Customer customer(Long id, String fullName, String email) {
		return customer(id, fullName, email, "555-0100");
	}

	private Customer customer(Long id, String fullName, String email, String phoneNumber) {
		return new Customer(id, fullName, email, phoneNumber);
	}
}
