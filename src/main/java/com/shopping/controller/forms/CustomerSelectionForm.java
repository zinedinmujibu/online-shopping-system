package com.shopping.controller.forms;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CustomerSelectionForm {
	@NotNull(message = "Choose a demo customer.")
	@Positive(message = "Choose a valid customer.")
	private Long customerId;

	public Long getCustomerId() {
		return customerId;
	}

	public void setCustomerId(Long customerId) {
		this.customerId = customerId;
	}
}
