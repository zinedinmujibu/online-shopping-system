package com.shopping.controller;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.shopping.controller.dto.CartResponse;
import com.shopping.controller.dto.ProductResponse;
import com.shopping.controller.dto.ReceiptResponse;
import com.shopping.controller.forms.AddToCartForm;
import com.shopping.controller.forms.ClothingProductForm;
import com.shopping.controller.forms.CustomerSelectionForm;
import com.shopping.controller.forms.ElectronicsProductForm;
import com.shopping.entity.CheckoutRecord;
import com.shopping.entity.Clothing;
import com.shopping.entity.Customer;
import com.shopping.entity.Electronics;
import com.shopping.entity.Payment;
import com.shopping.entity.Product;
import com.shopping.service.CartService;
import com.shopping.service.CartItemNotFoundException;
import com.shopping.service.CheckoutConflictException;
import com.shopping.service.CheckoutNotFoundException;
import com.shopping.service.CheckoutService;
import com.shopping.service.CustomerNotFoundException;
import com.shopping.service.CustomerService;
import com.shopping.service.ProductNotFoundException;
import com.shopping.service.ProductService;
import com.shopping.service.ReceiptService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
public class ShopWebController {
	private static final String DEMO_CUSTOMER_SESSION_KEY = "demoCustomerId";

	private final ProductService productService;
	private final CustomerService customerService;
	private final CartService cartService;
	private final CheckoutService checkoutService;
	private final ReceiptService receiptService;

	public ShopWebController(ProductService productService, CustomerService customerService,
			CartService cartService, CheckoutService checkoutService, ReceiptService receiptService) {
		this.productService = productService;
		this.customerService = customerService;
		this.cartService = cartService;
		this.checkoutService = checkoutService;
		this.receiptService = receiptService;
	}

	@ModelAttribute("selectedCustomer")
	public Customer selectedCustomer(HttpSession session) {
		Object customerId = session.getAttribute(DEMO_CUSTOMER_SESSION_KEY);
		if (customerId instanceof Long id) {
			return customerService.findCustomerById(id).orElse(null);
		}
		return null;
	}

	@GetMapping("/")
	public String home(Model model) {
		model.addAttribute("featuredProducts", productService.getAllProducts().stream()
				.limit(3).map(this::catalogItem).toList());
		return "home";
	}

	@GetMapping("/shop")
	public String shop(
			@RequestParam(required = false) String q,
			@RequestParam(required = false, defaultValue = "ALL") String category,
			Model model) {
		String query = q == null ? "" : q.trim();
		String normalizedCategory = category.toUpperCase(Locale.ROOT);
		List<CatalogItem> products = productService.getAllProducts().stream()
				.map(this::catalogItem)
				.filter(item -> query.isEmpty()
						|| item.product().name().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
				.filter(item -> normalizedCategory.equals("ALL")
						|| item.product().category().equals(normalizedCategory))
				.toList();
		model.addAttribute("products", products);
		model.addAttribute("query", query);
		model.addAttribute("category", normalizedCategory);
		return "shop";
	}

	@GetMapping("/shop/products/{id}")
	public String productDetails(@PathVariable Long id, Model model) {
		Product product = productService.findProductById(id)
				.orElseThrow(() -> new ProductNotFoundException(id));
		model.addAttribute("product", product);
		model.addAttribute("productInfo", ProductResponse.from(product));
		model.addAttribute("form", new AddToCartForm());
		model.addAttribute("description", descriptionFor(product));
		return "product-details";
	}

	@GetMapping("/customers/select")
	public String customerSelection(Model model) {
		model.addAttribute("customers", customerService.getAllCustomers());
		model.addAttribute("form", new CustomerSelectionForm());
		return "customer-select";
	}

	@PostMapping("/customers/select")
	public String selectCustomer(
			@Valid @ModelAttribute("form") CustomerSelectionForm form,
			BindingResult bindingResult,
			Model model,
			HttpSession session,
			RedirectAttributes redirectAttributes) {
		if (!bindingResult.hasErrors()
				&& customerService.findCustomerById(form.getCustomerId()).isEmpty()) {
			bindingResult.rejectValue("customerId", "customer.missing", "That demo customer is no longer available.");
		}
		if (bindingResult.hasErrors()) {
			model.addAttribute("customers", customerService.getAllCustomers());
			return "customer-select";
		}
		session.setAttribute(DEMO_CUSTOMER_SESSION_KEY, form.getCustomerId());
		redirectAttributes.addFlashAttribute("successMessage", "Demo customer selected.");
		return "redirect:/shop";
	}

	@GetMapping("/cart")
	public String cart(HttpSession session, Model model) {
		Optional<Customer> customer = currentCustomer(session);
		if (customer.isEmpty()) {
			return "redirect:/customers/select";
		}
		model.addAttribute("customer", customer.get());
		model.addAttribute("cart", CartResponse.from(customer.get().getId(),
				cartService.getCart(customer.get().getId())));
		return "cart";
	}

	@PostMapping("/cart/items")
	public String addToCart(
			@Valid @ModelAttribute("form") AddToCartForm form,
			BindingResult bindingResult,
			HttpSession session,
			RedirectAttributes redirectAttributes) {
		Optional<Customer> customer = currentCustomer(session);
		if (customer.isEmpty()) {
			return "redirect:/customers/select";
		}
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", "Enter a valid product and quantity.");
			return "redirect:/shop";
		}
		cartService.addProduct(customer.get().getId(), form.getProductId(), form.getQuantity());
		redirectAttributes.addFlashAttribute("successMessage", "Product added to your cart.");
		return "redirect:/cart";
	}

	@PostMapping("/cart/items/{productId}/update")
	public String updateCartItem(
			@PathVariable Long productId,
			@RequestParam int quantity,
			HttpSession session,
			RedirectAttributes redirectAttributes) {
		Optional<Customer> customer = currentCustomer(session);
		if (customer.isEmpty()) {
			return "redirect:/customers/select";
		}
		cartService.updateQuantity(customer.get().getId(), productId, quantity);
		redirectAttributes.addFlashAttribute("successMessage", "Cart quantity updated.");
		return "redirect:/cart";
	}

	@PostMapping("/cart/items/{productId}/remove")
	public String removeCartItem(
			@PathVariable Long productId,
			HttpSession session,
			RedirectAttributes redirectAttributes) {
		Optional<Customer> customer = currentCustomer(session);
		if (customer.isEmpty()) {
			return "redirect:/customers/select";
		}
		cartService.removeProduct(customer.get().getId(), productId);
		redirectAttributes.addFlashAttribute("successMessage", "Product removed from your cart.");
		return "redirect:/cart";
	}

	@PostMapping("/cart/clear")
	public String clearCart(HttpSession session, RedirectAttributes redirectAttributes) {
		Optional<Customer> customer = currentCustomer(session);
		if (customer.isEmpty()) {
			return "redirect:/customers/select";
		}
		cartService.clearCart(customer.get().getId());
		redirectAttributes.addFlashAttribute("successMessage", "Your cart has been cleared.");
		return "redirect:/cart";
	}

	@GetMapping("/checkout")
	public String checkoutPage(HttpSession session, Model model) {
		Optional<Customer> customer = currentCustomer(session);
		if (customer.isEmpty()) {
			return "redirect:/customers/select";
		}
		model.addAttribute("customer", customer.get());
		model.addAttribute("cart", CartResponse.from(customer.get().getId(),
				cartService.getCart(customer.get().getId())));
		return "checkout";
	}

	@PostMapping("/checkout")
	public String checkout(HttpSession session, RedirectAttributes redirectAttributes) {
		Optional<Customer> customer = currentCustomer(session);
		if (customer.isEmpty()) {
			return "redirect:/customers/select";
		}
		CheckoutRecord checkout = checkoutService.checkout(customer.get().getId());
		if (checkout.paymentStatus() != Payment.Status.SUCCESS) {
			redirectAttributes.addFlashAttribute("errorMessage",
					"Simulated payment was not successful. Your cart has been preserved.");
			return "redirect:/checkout";
		}
		redirectAttributes.addFlashAttribute("successMessage", "Purchase completed successfully.");
		return "redirect:/receipts/" + checkout.checkoutId();
	}

	@GetMapping("/receipts/{checkoutId}")
	public String receipt(@PathVariable Long checkoutId, HttpSession session, Model model) {
		Optional<Customer> customer = currentCustomer(session);
		if (customer.isEmpty()) {
			return "redirect:/customers/select";
		}
		model.addAttribute("receipt", ReceiptResponse.from(
				receiptService.getReceipt(customer.get().getId(), checkoutId)));
		return "receipt";
	}

	@GetMapping("/admin/products")
	public String adminProducts(Model model) {
		model.addAttribute("products", productService.getAllProducts().stream()
				.map(ProductResponse::from).toList());
		model.addAttribute("electronicsForm", new ElectronicsProductForm());
		model.addAttribute("clothingForm", new ClothingProductForm());
		return "admin-products";
	}

	@PostMapping("/admin/products/electronics")
	public String addElectronics(
			@Valid @ModelAttribute("electronicsForm") ElectronicsProductForm form,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("products", productService.getAllProducts().stream()
					.map(ProductResponse::from).toList());
			model.addAttribute("clothingForm", new ClothingProductForm());
			return "admin-products";
		}
		productService.addProduct(new Electronics(null, form.getName(), form.getPrice(),
				form.getWarrantyMonths(), form.getWarrantyCharge()));
		redirectAttributes.addFlashAttribute("successMessage", "Electronics product added.");
		return "redirect:/admin/products";
	}

	@PostMapping("/admin/products/clothing")
	public String addClothing(
			@Valid @ModelAttribute("clothingForm") ClothingProductForm form,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("products", productService.getAllProducts().stream()
					.map(ProductResponse::from).toList());
			model.addAttribute("electronicsForm", new ElectronicsProductForm());
			return "admin-products";
		}
		productService.addProduct(new Clothing(null, form.getName(), form.getPrice(),
				form.getSize(), form.getColor(), form.getDiscountPercentage()));
		redirectAttributes.addFlashAttribute("successMessage", "Clothing product added.");
		return "redirect:/admin/products";
	}

	@PostMapping("/admin/products/{id}/delete")
	public String deleteProduct(@PathVariable Long id, RedirectAttributes redirectAttributes) {
		if (!productService.removeProductById(id)) {
			throw new ProductNotFoundException(id);
		}
		redirectAttributes.addFlashAttribute("successMessage", "Product removed from the catalog.");
		return "redirect:/admin/products";
	}

	@ExceptionHandler({ProductNotFoundException.class, CustomerNotFoundException.class,
			CheckoutNotFoundException.class, CartItemNotFoundException.class})
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String handleWebNotFound(RuntimeException exception, Model model) {
		model.addAttribute("status", 404);
		model.addAttribute("message", exception.getMessage());
		return "error";
	}

	@ExceptionHandler(CheckoutConflictException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public String handleWebConflict(CheckoutConflictException exception, Model model) {
		model.addAttribute("status", 409);
		model.addAttribute("message", exception.getMessage());
		return "error";
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String handleWebBadRequest(IllegalArgumentException exception, Model model) {
		model.addAttribute("status", 400);
		model.addAttribute("message", exception.getMessage());
		return "error";
	}

	private Optional<Customer> currentCustomer(HttpSession session) {
		Object customerId = session.getAttribute(DEMO_CUSTOMER_SESSION_KEY);
		if (customerId instanceof Long id) {
			return customerService.findCustomerById(id);
		}
		return Optional.empty();
	}

	private String descriptionFor(Product product) {
		if (product instanceof Electronics) {
			return "Everyday technology with transparent warranty pricing.";
		}
		if (product instanceof Clothing) {
			return "Comfortable wardrobe essentials with clear size and color details.";
		}
		return "A featured item from our in-memory catalog.";
	}

	private CatalogItem catalogItem(Product product) {
		return new CatalogItem(ProductResponse.from(product), descriptionFor(product));
	}

	private record CatalogItem(ProductResponse product, String description) {
	}
}
