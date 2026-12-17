package com.shopping.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.shopping.controller.dto.CustomerRegistrationRequest;
import com.shopping.controller.dto.CustomerResponse;
import com.shopping.controller.dto.CustomerUpdateRequest;
import com.shopping.entity.Customer;
import com.shopping.service.CustomerNotFoundException;
import com.shopping.service.CustomerService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

@Validated
@RestController
@RequestMapping("/api/customers")
public class CustomerController {
	private final CustomerService customerService;

	public CustomerController(CustomerService customerService) {
		this.customerService = customerService;
	}

	@PostMapping
	public ResponseEntity<CustomerResponse> registerCustomer(
			@Valid @RequestBody CustomerRegistrationRequest request) {
		Customer customer = new Customer(null, request.fullName(), request.email(), request.phoneNumber());
		Customer registered = customerService.registerCustomer(customer);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(registered.getId())
				.toUri();
		return ResponseEntity.created(location).body(CustomerResponse.from(registered));
	}

	@GetMapping
	public List<CustomerResponse> getAllCustomers() {
		return customerService.getAllCustomers().stream().map(CustomerResponse::from).toList();
	}

	@GetMapping("/{id}")
	public CustomerResponse getCustomerById(@PathVariable @Positive Long id) {
		Customer customer = customerService.findCustomerById(id)
				.orElseThrow(() -> new CustomerNotFoundException(id));
		return CustomerResponse.from(customer);
	}

	@GetMapping("/search")
	public CustomerResponse getCustomerByEmail(
			@RequestParam @NotBlank @Email String email) {
		Customer customer = customerService.findCustomerByEmail(email)
				.orElseThrow(() -> new CustomerNotFoundException(email));
		return CustomerResponse.from(customer);
	}

	@PutMapping("/{id}")
	public CustomerResponse updateCustomer(
			@PathVariable @Positive Long id,
			@Valid @RequestBody CustomerUpdateRequest request) {
		Customer updatedCustomer = new Customer(id, request.fullName(), request.email(), request.phoneNumber());
		return CustomerResponse.from(customerService.updateCustomerInformation(id, updatedCustomer));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteCustomer(@PathVariable @Positive Long id) {
		if (!customerService.removeCustomerById(id)) {
			throw new CustomerNotFoundException(id);
		}
		return ResponseEntity.ok().build();
	}
}
