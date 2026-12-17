package com.shopping.controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CustomerRegistrationRequest(
		@NotBlank String fullName,
		@NotBlank @Email String email,
		@NotBlank @Pattern(regexp = "^\\+?[0-9]{7,15}$",
				message = "Phone number must contain 7 to 15 digits, optionally prefixed by +")
		String phoneNumber) {
}
