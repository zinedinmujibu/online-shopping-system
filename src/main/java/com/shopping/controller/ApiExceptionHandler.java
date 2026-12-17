package com.shopping.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.shopping.controller.dto.ApiError;
import com.shopping.service.CartItemNotFoundException;
import com.shopping.service.CheckoutConflictException;
import com.shopping.service.CheckoutNotFoundException;
import com.shopping.service.CustomerEmailConflictException;
import com.shopping.service.CustomerNotFoundException;
import com.shopping.service.ProductNotFoundException;

import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler({
			ProductNotFoundException.class,
			CustomerNotFoundException.class,
			CartItemNotFoundException.class,
			CheckoutNotFoundException.class
	})
	public ResponseEntity<ApiError> handleResourceNotFound(RuntimeException exception) {
		return error(HttpStatus.NOT_FOUND, exception.getMessage());
	}

	@ExceptionHandler(CustomerEmailConflictException.class)
	public ResponseEntity<ApiError> handleDuplicateCustomerEmail(CustomerEmailConflictException exception) {
		return error(HttpStatus.CONFLICT, exception.getMessage());
	}

	@ExceptionHandler(CheckoutConflictException.class)
	public ResponseEntity<ApiError> handleCheckoutConflict(CheckoutConflictException exception) {
		return error(HttpStatus.CONFLICT, exception.getMessage());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ApiError> handleInvalidInput(IllegalArgumentException exception) {
		return error(HttpStatus.BAD_REQUEST, exception.getMessage());
	}

	@ExceptionHandler({
			MethodArgumentNotValidException.class,
			HttpMessageNotReadableException.class,
			HandlerMethodValidationException.class,
			ConstraintViolationException.class,
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class
	})
	public ResponseEntity<ApiError> handleInvalidRequest(Exception exception) {
		return error(HttpStatus.BAD_REQUEST, "Request body is invalid");
	}

	private ResponseEntity<ApiError> error(HttpStatus status, String message) {
		return ResponseEntity.status(status)
				.body(new ApiError(status.value(), status.getReasonPhrase(), message));
	}
}
