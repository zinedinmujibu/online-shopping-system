package com.shopping.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.shopping.controller.dto.ClothingRequest;
import com.shopping.controller.dto.ElectronicsRequest;
import com.shopping.controller.dto.ProductResponse;
import com.shopping.entity.Clothing;
import com.shopping.entity.Electronics;
import com.shopping.entity.Product;
import com.shopping.service.ProductNotFoundException;
import com.shopping.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/products")
public class ProductController {
	private final ProductService productService;

	public ProductController(ProductService productService) {
		this.productService = productService;
	}

	@GetMapping
	public List<ProductResponse> getAllProducts() {
		return productService.getAllProducts().stream().map(ProductResponse::from).toList();
	}

	@GetMapping("/{id}")
	public ProductResponse getProductById(@PathVariable Long id) {
		Product product = productService.findProductById(id)
				.orElseThrow(() -> new ProductNotFoundException(id));
		return ProductResponse.from(product);
	}

	@GetMapping("/search")
	public List<ProductResponse> searchProducts(@RequestParam String name) {
		return productService.searchProductsByName(name).stream().map(ProductResponse::from).toList();
	}

	@PostMapping("/electronics")
	public ResponseEntity<ProductResponse> addElectronics(@Valid @RequestBody ElectronicsRequest request) {
		Electronics electronics = new Electronics(null, request.name(), request.price(),
				request.warrantyMonths(), request.warrantyCharge());
		Product created = productService.addProduct(electronics);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.replacePath("/api/products/{id}")
				.buildAndExpand(created.getId())
				.toUri();
		return ResponseEntity.created(location).body(ProductResponse.from(created));
	}

	@PostMapping("/clothing")
	public ResponseEntity<ProductResponse> addClothing(@Valid @RequestBody ClothingRequest request) {
		Clothing clothing = new Clothing(null, request.name(), request.price(), request.size(),
				request.color(), request.discountPercentage());
		Product created = productService.addProduct(clothing);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.replacePath("/api/products/{id}")
				.buildAndExpand(created.getId())
				.toUri();
		return ResponseEntity.created(location).body(ProductResponse.from(created));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> removeProduct(@PathVariable Long id) {
		if (!productService.removeProductById(id)) {
			throw new ProductNotFoundException(id);
		}
		return ResponseEntity.ok().build();
	}
}
