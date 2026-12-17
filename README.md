# Online Shopping Management System

## Project overview

An educational online shopping management system developed as a Spring Boot web application. It demonstrates the core shopping workflow—from browsing products to a simulated checkout and printable receipt—while keeping business logic in Java services and the domain model.

## Objectives

- Demonstrate encapsulation, inheritance, abstraction, and runtime polymorphism using a practical domain model.
- Provide REST APIs and a responsive server-rendered website over the same business services.
- Keep all application data in in-memory Java collections; no database or persistence layer is used.
- Demonstrate a complete but non-financial purchase flow without real payment processing.

## Technologies

- OpenJDK 21
- Spring Boot 4.2.0 and Maven
- Spring MVC / REST
- Thymeleaf templates
- Bootstrap 5 (loaded from its public CDN) and custom CSS
- Jakarta Bean Validation
- JUnit and Spring Boot test support
- Java collections and `BigDecimal`

## Prerequisites

- Java 21 available as `java`
- Maven available as `mvn`
- Internet access when loading Bootstrap from its CDN

Confirm the tools are available:

```bash
java -version
mvn -version
```

## Install, test, and run

From the project directory:

```bash
mvn -B clean test
mvn spring-boot:run
```

When startup completes, open [http://localhost:8080](http://localhost:8080). The default web port can be changed for a local run with:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

The project has no database setup or credential requirements.

## Features

- Sample electronics, clothing, and customers are loaded into memory at startup.
- Product catalog search, category filtering, details, and demo catalog management.
- Demo customer selection stored in the browser's HTTP session.
- Customer-specific cart operations and polymorphic price totals.
- Simulated checkout and immutable purchase snapshots.
- Stable, application-local receipt numbers and printable receipt pages.
- REST API and Thymeleaf website use the same services.

### Website routes

- `/` — home page and featured products
- `/shop` — product catalog with search and category filters
- `/shop/products/{id}` — product details and calculated price
- `/customers/select` — choose an existing demo customer
- `/cart` — view and manage the selected customer's cart
- `/checkout` — review the order and perform simulated checkout
- `/receipts/{checkoutId}` — printable receipt for a successful checkout
- `/admin/products` — add or remove products from the demo catalog

The demo customer picker is not authentication. Product management is also intentionally unprotected. Do not expose this educational demo as a production service.

### REST API

Existing API routes remain available alongside the website:

- Products: `/api/products`, `/api/products/{id}`, `/api/products/search?name=...`, product creation and deletion routes.
- Customers: `/api/customers`, customer lookup, search, update, and removal routes.
- Cart: `/api/customers/{customerId}/cart` and its item routes.
- Checkout/history: `/api/customers/{customerId}/checkout` and `/api/customers/{customerId}/checkouts...`.
- Receipts: `/api/customers/{customerId}/checkouts/{checkoutId}/receipt` and `/api/customers/{customerId}/receipts`.

See the sections below for request and response examples.

## Project structure

```text
src/
├── main/
│   ├── java/com/shopping/
│   │   ├── controller/       REST and web controllers, DTOs, and form models
│   │   ├── entity/           Plain Java domain objects and immutable snapshots
│   │   ├── service/          In-memory business logic and sample-data loading
│   │   ├── config/           Application configuration
│   │   └── OnlineShoppingSystemApplication.java
│   └── resources/
│       ├── templates/        Thymeleaf pages and reusable fragments
│       ├── static/css/       Responsive application styling
│       └── application.properties
└── test/java/com/shopping/   Domain, service, controller, and context tests
```

## Testing

Run the complete test suite:

```bash
mvn -B clean test
```

Tests cover domain validation and OOP behavior, product/customer/cart services, checkout and receipt behavior, REST responses, and Thymeleaf web routes and form validation. Test checkout data is created in isolated in-memory test instances.

## Known limitations

- Products, customers, carts, checkout history, and receipts are temporary and reset when the application stops.
- There is no database, user authentication, authorization, inventory tracking, or multi-instance coordination.
- Payment is simulated locally; no card information is requested and no payment provider is contacted.
- Demo customer selection and product management are intentionally unprotected and intended only for local educational use.
- Bootstrap assets require network access to the configured public CDN.

## Project packages

- `controller` — web and MVC controllers
- `entity` — plain Java domain model classes
- `service` — product and sample-data services using in-memory Java collections
- `config` — application configuration

## Object-oriented domain foundation

- `Product` is an abstract base class. `Electronics` and `Clothing` inherit its optional ID, name, and base-price fields and override `calculatePrice()`.
- Calling `calculatePrice()` through a `Product` reference demonstrates runtime polymorphism; the actual product object chooses the calculation.
- Private fields, getters, and setters that validate assigned values demonstrate encapsulation. Monetary calculations use `BigDecimal` and round to two decimal places using `HALF_UP`.
- `ShoppingCart` stores `CartItem` objects and totals them by calling each product's overridden price method.
- `Payment` only simulates a result; it does not contact a payment provider or handle card data.

## Product and customer APIs

Product data is held in memory and resets when the application stops. Six sample products (Laptop, Smartphone, Headphones, T-Shirt, Jeans, and Jacket) are loaded once at startup. The API supports listing, lookup by ID, name search, adding electronics and clothing, and deleting products under `/api/products`.

Customer data is also held in memory and resets when the application stops. Three fictional sample customers using `example.com` addresses are loaded once at startup. Customer registration and updates validate names, email addresses, and phone numbers; emails are unique without regard to case.

Customer endpoints:

- `POST /api/customers` — register a customer (`201 Created`)
- `GET /api/customers` — list customers
- `GET /api/customers/{id}` — retrieve a customer by ID
- `GET /api/customers/search?email=...` — retrieve a customer by email
- `PUT /api/customers/{id}` — update customer information
- `DELETE /api/customers/{id}` — remove a customer

Example registration request:

```json
{
  "fullName": "Alex Morgan",
  "email": "alex.morgan@example.com",
  "phoneNumber": "+15551230001"
}
```

In-memory data is temporary: it is not persisted across application restarts, and this project does not use a database.

## Shopping carts

Each customer has an independent in-memory cart. Adding a product already in the cart increases its quantity; updating, removing, viewing, and clearing items are supported. Cart totals call each product's overridden `calculatePrice()` method, so electronics warranty charges and clothing discounts are handled polymorphically. Cart data resets when the application stops.

Cart endpoints:

- `GET /api/customers/{customerId}/cart` — view items and total
- `POST /api/customers/{customerId}/cart/items` — add a product (or increase its quantity)
- `PUT /api/customers/{customerId}/cart/items/{productId}` — set an item's quantity
- `DELETE /api/customers/{customerId}/cart/items/{productId}` — remove an item
- `DELETE /api/customers/{customerId}/cart` — clear the cart

Example add-product request:

```json
{
  "productId": 1,
  "quantity": 2
}
```

The add endpoint returns the updated cart with `201 Created`; cart reads and updates return `200 OK`. Missing customers, products, or cart items return `404 Not Found`; invalid IDs or quantities return `400 Bad Request`.

## Simulated checkout

Checkout validates the customer's cart against the current in-memory product catalog, calculates each item's price polymorphically through `Product.calculatePrice()`, and passes the total to the local `Payment` simulator. Positive totals succeed by default; invalid or non-positive totals fail. No card details or external payment provider are used. A successful checkout is recorded and then clears that customer's cart. A simulated failure is recorded as `FAILED`, returns `409 Conflict`, and preserves the cart.

Checkout endpoints:

- `POST /api/customers/{customerId}/checkout` — attempt checkout (`200 OK` on success, `409 Conflict` for a controlled simulated failure or checkout-in-progress conflict, `400 Bad Request` for an empty cart)
- `GET /api/customers/{customerId}/checkouts` — list that customer's checkout attempts
- `GET /api/customers/{customerId}/checkouts/{checkoutId}` — retrieve one checkout belonging to that customer

Example request (no body is required):

```http
POST /api/customers/1/checkout
```

Example successful response:

```json
{
  "checkoutId": 1,
  "customerId": 1,
  "products": [
    {
      "productId": 1,
      "name": "Laptop",
      "quantity": 2,
      "unitPrice": 110.00,
      "subtotal": 220.00
    }
  ],
  "totalAmount": 220.00,
  "paymentStatus": "SUCCESS",
  "timestamp": "2026-12-17T00:00:00Z"
}
```

Checkout records contain immutable snapshots of product names, IDs, quantities, unit prices, subtotals, payment status, and timestamp. Customer checkout history and cart contents exist only in memory and reset when the application stops. A failed payment attempt is also retained in checkout history; checkout records are scoped to their customer.

## Purchase receipts

Successful checkouts can be retrieved as immutable purchase receipts. Receipt generation copies the completed checkout's product and price snapshot, so it does not re-read current product prices or change historical totals. The receipt includes the customer name and email at the time the receipt is first generated.

Receipt endpoints:

- `GET /api/customers/{customerId}/checkouts/{checkoutId}/receipt` — generate or retrieve the receipt for a successful checkout
- `GET /api/customers/{customerId}/receipts` — list receipts for that customer's successful checkouts

Example receipt response:

```json
{
  "receiptNumber": "RCP-00000001",
  "checkoutId": 1,
  "customerId": 1,
  "customerName": "Alex Morgan",
  "customerEmail": "alex.morgan@example.com",
  "purchaseDateTime": "2026-12-17T00:00:00Z",
  "products": [
    {
      "productId": 1,
      "name": "Laptop",
      "quantity": 2,
      "unitPrice": 110.00,
      "subtotal": 220.00
    }
  ],
  "grandTotal": 220.00,
  "paymentStatus": "SUCCESS"
}
```

Receipt numbers use a sequential `RCP-` prefix and are assigned once per successful checkout. Repeated and concurrent requests for the same checkout return the same receipt number; different checkouts receive distinct numbers during the current application run. Receipts and numbering are in-memory only, scoped to this running application, and reset when it stops. Missing customers or checkouts return `404 Not Found`; invalid IDs return `400 Bad Request`; failed-payment checkouts cannot produce receipts and return `409 Conflict`.

## Web interface

The Thymeleaf website is available at `/` and reuses the same in-memory services and pricing logic as the REST API:

- `/` — welcome page and featured products
- `/shop` — responsive catalog with name search and category filters
- `/shop/products/{id}` — product details and calculated price
- `/customers/select` — select a sample demo customer for the current browser session
- `/cart` — view and manage that customer's cart
- `/checkout` — review the order and complete a simulated checkout
- `/receipts/{checkoutId}` — printable receipt after a successful checkout
- `/admin/products` — add or remove catalog products

The demo customer selection is a session convenience, **not secure authentication**. The admin page is also intentionally unprotected because authentication is outside this project scope. Checkout never requests card details and does not connect to a real payment gateway. The interface uses Bootstrap 5 from its public CDN and custom responsive styling in `src/main/resources/static/css/site.css`. Catalog items, customers, carts, checkouts, and receipts remain temporary in-memory data and reset when the application stops.
