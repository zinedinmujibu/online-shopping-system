package com.shopping.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.shopping.entity.Customer;
import com.shopping.service.CustomerEmailConflictException;
import com.shopping.service.CustomerNotFoundException;
import com.shopping.service.CustomerService;

@WebMvcTest(CustomerController.class)
class CustomerControllerTests {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CustomerService customerService;

	@Test
	void registersCustomerAndReturnsCreatedResponse() throws Exception {
		when(customerService.registerCustomer(any(Customer.class)))
				.thenReturn(customer(1L, "Alex Morgan", "alex@example.com"));

		mockMvc.perform(post("/api/customers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validRequest("Alex Morgan", "alex@example.com", "+15551230001")))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "http://localhost/api/customers/1"))
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.fullName").value("Alex Morgan"));
	}

	@Test
	void listsCustomers() throws Exception {
		when(customerService.getAllCustomers())
				.thenReturn(List.of(customer(1L, "Alex Morgan", "alex@example.com")));

		mockMvc.perform(get("/api/customers"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].email").value("alex@example.com"));
	}

	@Test
	void findsCustomerById() throws Exception {
		when(customerService.findCustomerById(1L))
				.thenReturn(Optional.of(customer(1L, "Alex Morgan", "alex@example.com")));

		mockMvc.perform(get("/api/customers/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.fullName").value("Alex Morgan"));
	}

	@Test
	void findsCustomerByEmail() throws Exception {
		when(customerService.findCustomerByEmail("alex@example.com"))
				.thenReturn(Optional.of(customer(1L, "Alex Morgan", "alex@example.com")));

		mockMvc.perform(get("/api/customers/search").param("email", "alex@example.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("alex@example.com"));
	}

	@Test
	void updatesCustomerInformation() throws Exception {
		when(customerService.updateCustomerInformation(
				org.mockito.ArgumentMatchers.eq(1L), any(Customer.class)))
				.thenReturn(customer(1L, "Alex Updated", "alex@example.com"));

		mockMvc.perform(put("/api/customers/1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validRequest("Alex Updated", "alex@example.com", "+15551230009")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fullName").value("Alex Updated"))
				.andExpect(jsonPath("$.id").value(1));
	}

	@Test
	void deletesCustomer() throws Exception {
		when(customerService.removeCustomerById(1L)).thenReturn(true);

		mockMvc.perform(delete("/api/customers/1"))
				.andExpect(status().isOk());
	}

	@Test
	void rejectsDuplicateEmailWithConflictStatus() throws Exception {
		when(customerService.registerCustomer(any(Customer.class)))
				.thenThrow(new CustomerEmailConflictException("alex@example.com"));

		mockMvc.perform(post("/api/customers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validRequest("Alex Morgan", "alex@example.com", "+15551230001")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("A customer with email alex@example.com already exists"));
	}

	@Test
	void rejectsInvalidEmailWithBadRequest() throws Exception {
		mockMvc.perform(post("/api/customers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validRequest("Alex Morgan", "not-an-email", "+15551230001")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void rejectsBlankNameWithBadRequest() throws Exception {
		mockMvc.perform(post("/api/customers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validRequest(" ", "alex@example.com", "+15551230001")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void rejectsInvalidPhoneNumberWithBadRequest() throws Exception {
		mockMvc.perform(post("/api/customers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validRequest("Alex Morgan", "alex@example.com", "555-0100")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void rejectsInvalidUpdateRequestsWithBadRequest() throws Exception {
		mockMvc.perform(put("/api/customers/1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validRequest("Alex Morgan", "alex@example.com", "+123456")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void returnsNotFoundForMissingCustomers() throws Exception {
		when(customerService.findCustomerById(99L)).thenReturn(Optional.empty());
		when(customerService.findCustomerByEmail("missing@example.com")).thenReturn(Optional.empty());
		when(customerService.updateCustomerInformation(
				org.mockito.ArgumentMatchers.eq(99L), any(Customer.class)))
				.thenThrow(new CustomerNotFoundException(99L));
		when(customerService.removeCustomerById(99L)).thenReturn(false);

		mockMvc.perform(get("/api/customers/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
		mockMvc.perform(get("/api/customers/search").param("email", "missing@example.com"))
				.andExpect(status().isNotFound());
		mockMvc.perform(put("/api/customers/99")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validRequest("Missing Customer", "missing@example.com", "+15551230001")))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/customers/99"))
				.andExpect(status().isNotFound());
	}

	@Test
	void rejectsNonPositiveCustomerIdsWithBadRequest() throws Exception {
		mockMvc.perform(get("/api/customers/0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	private Customer customer(Long id, String fullName, String email) {
		return new Customer(id, fullName, email, "+15551230001");
	}

	private String validRequest(String fullName, String email, String phoneNumber) {
		return """
				{
				  "fullName": "%s",
				  "email": "%s",
				  "phoneNumber": "%s"
				}
				""".formatted(fullName, email, phoneNumber);
	}
}
