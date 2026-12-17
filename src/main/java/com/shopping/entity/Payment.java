package com.shopping.entity;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

@Component
public class Payment {
	public enum Status {
		SUCCESS,
		FAILED
	}

	public Status processPayment(BigDecimal amount) {
		if (amount == null || amount.signum() <= 0) {
			return Status.FAILED;
		}
		return Status.SUCCESS;
	}
}
