package com.shopping.entity;

public class Customer {
	private Long id;
	private String fullName;
	private String email;
	private String phoneNumber;

	public Customer(Long id, String fullName, String email, String phoneNumber) {
		setId(id);
		setFullName(fullName);
		setEmail(email);
		setPhoneNumber(phoneNumber);
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		if (id != null && id < 0) {
			throw new IllegalArgumentException("Customer ID cannot be negative");
		}
		this.id = id;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		if (fullName == null || fullName.isBlank()) {
			throw new IllegalArgumentException("Customer name cannot be blank");
		}
		this.fullName = fullName.trim();
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		if (email == null) {
			throw new IllegalArgumentException("Customer email is invalid");
		}
		String normalizedEmail = email.trim();
		if (!normalizedEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
			throw new IllegalArgumentException("Customer email is invalid");
		}
		this.email = normalizedEmail;
	}

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public void setPhoneNumber(String phoneNumber) {
		if (phoneNumber == null || phoneNumber.isBlank()) {
			throw new IllegalArgumentException("Customer phone number cannot be blank");
		}
		this.phoneNumber = phoneNumber.trim();
	}
}
