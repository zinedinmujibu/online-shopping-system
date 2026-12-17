package com.shopping.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.shopping.entity.Customer;

@Service
public class CustomerService {
	private final ArrayList<Customer> customers = new ArrayList<>();
	private long nextId = 1;

	public synchronized Customer registerCustomer(Customer customer) {
		Objects.requireNonNull(customer, "Customer cannot be null");
		Customer storedCustomer = copyCustomer(customer);
		Long id = storedCustomer.getId();

		if (id == null) {
			storedCustomer.setId(generateId());
		} else {
			validateId(id);
			if (containsId(id)) {
				throw new IllegalArgumentException("A customer with ID " + id + " already exists");
			}
			if (id >= nextId) {
				nextId = id == Long.MAX_VALUE ? Long.MAX_VALUE : id + 1;
			}
		}

		ensureEmailIsUnique(storedCustomer.getEmail(), null);
		customers.add(storedCustomer);
		return copyCustomer(storedCustomer);
	}

	public synchronized List<Customer> getAllCustomers() {
		return customers.stream().map(CustomerService::copyCustomer).toList();
	}

	public synchronized Optional<Customer> findCustomerById(Long id) {
		validateId(id);
		return customers.stream()
				.filter(customer -> customer.getId().equals(id))
				.findFirst()
				.map(CustomerService::copyCustomer);
	}

	public synchronized Optional<Customer> findCustomerByEmail(String email) {
		String normalizedEmail = normalizeEmail(email);
		return customers.stream()
				.filter(customer -> normalizeEmail(customer.getEmail()).equals(normalizedEmail))
				.findFirst()
				.map(CustomerService::copyCustomer);
	}

	public synchronized Customer updateCustomerInformation(Long id, Customer updatedCustomer) {
		validateId(id);
		Objects.requireNonNull(updatedCustomer, "Updated customer cannot be null");

		int customerIndex = findCustomerIndexById(id);
		if (customerIndex < 0) {
			throw new CustomerNotFoundException(id);
		}

		Customer replacement = new Customer(id, updatedCustomer.getFullName(),
				updatedCustomer.getEmail(), updatedCustomer.getPhoneNumber());
		ensureEmailIsUnique(replacement.getEmail(), id);
		customers.set(customerIndex, replacement);
		return copyCustomer(replacement);
	}

	public synchronized boolean removeCustomerById(Long id) {
		validateId(id);
		return customers.removeIf(customer -> customer.getId().equals(id));
	}

	private long generateId() {
		long candidate = nextId;
		for (long attempts = 0; attempts <= customers.size(); attempts++) {
			if (!containsId(candidate)) {
				nextId = candidate == Long.MAX_VALUE ? 1 : candidate + 1;
				return candidate;
			}
			candidate = candidate == Long.MAX_VALUE ? 1 : candidate + 1;
		}
		throw new IllegalStateException("No more customer IDs are available");
	}

	private boolean containsId(long id) {
		for (Customer customer : customers) {
			if (customer.getId() == id) {
				return true;
			}
		}
		return false;
	}

	private int findCustomerIndexById(Long id) {
		for (int index = 0; index < customers.size(); index++) {
			if (customers.get(index).getId().equals(id)) {
				return index;
			}
		}
		return -1;
	}

	private void ensureEmailIsUnique(String email, Long excludedCustomerId) {
		String normalizedEmail = normalizeEmail(email);
		boolean duplicate = customers.stream()
				.anyMatch(customer -> !customer.getId().equals(excludedCustomerId)
						&& normalizeEmail(customer.getEmail()).equals(normalizedEmail));
		if (duplicate) {
			throw new CustomerEmailConflictException(email);
		}
	}

	private String normalizeEmail(String email) {
		if (email == null) {
			throw new IllegalArgumentException("Customer email is invalid");
		}
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		if (!normalizedEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
			throw new IllegalArgumentException("Customer email is invalid");
		}
		return normalizedEmail;
	}

	private void validateId(Long id) {
		if (id == null || id <= 0) {
			throw new IllegalArgumentException("Customer ID must be greater than zero");
		}
	}

	private static Customer copyCustomer(Customer customer) {
		Objects.requireNonNull(customer, "Customer cannot be null");
		return new Customer(customer.getId(), customer.getFullName(), customer.getEmail(),
				customer.getPhoneNumber());
	}
}
