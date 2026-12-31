# MakerHub — Independent Makers Marketplace

**Author:** Hitesh Sinha

**Assignment:** Spring Boot Lab 02

**Repository:** https://github.com/HITESH-235/MakerHub

MakerHub is a REST API for independent sellers and their product listings. It stores seller profiles, products, tags, and product ownership in a relational database.

## Technology and structure

Java 21 target, Spring Boot 3.5.16, Spring Web, Spring Data JPA, Maven, and H2. The `controller` package binds HTTP requests, `service` applies business rules and maps DTOs, `repository` runs JPA queries, `entity` defines stored data, and `dto` defines the API contract. A `Product` has a required many-to-one relationship to a `SellerProfile`; one seller can own many products.

## Run and test

Install a JDK 21 or newer. From the project root:

```bash
./mvnw clean verify
./mvnw spring-boot:run
```

The API runs at `http://localhost:8080`. The main application uses the file based H2 database at `./data/makerhub`. Records survive application restarts. Automated tests override that URL with an isolated in-memory H2 database. `data/` and `target/` are ignored by Git. To start with a fresh local database, stop the application and remove the `data/` directory.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/profiles` | Create a seller |
| GET | `/api/profiles` | List sellers |
| GET | `/api/profiles/{id}` | Get a seller |
| PUT | `/api/profiles/{id}` | Replace a seller |
| PATCH | `/api/profiles/{id}` | Update supplied seller fields |
| GET | `/api/profiles/search?tag=ceramics` | Search sellers by complete tag |
| POST | `/api/listings` | Create a product |
| GET | `/api/listings` | List products |
| GET | `/api/listings/{id}` | Get a product |
| PUT | `/api/listings/{id}` | Replace a product |
| PATCH | `/api/listings/{id}` | Update supplied product fields |
| GET | `/api/listings/search?tag=drinkware` | Search products by complete tag |
| GET | `/api/listings/by-owner/{ownerId}` | List one seller's products |

Collection responses are JSON arrays. Searches match complete tags without regard to case and return each matching record once. Empty results return `[]`.

## Requests and DTOs

Create a seller with `POST /api/profiles`:

```json
{"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}
```

The response adds the generated `id` and returns HTTP 201. Use that ID as `ownerId` when creating a product with `POST /api/listings`:

```json
{"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":1}
```

Replace `1` with the actual seller ID. Product responses include `id`, `name`, `description`, `tags`, and `ownerId`. Seller responses include `id`, `shopName`, `email`, `description`, and `tags`. Request DTOs omit generated IDs. The API never returns persistence entities directly.

`PUT` requires every editable field and replaces their values while keeping the generated ID. `PATCH` changes only fields present in the JSON object. Explicit `null` for any field is rejected with HTTP 400; `{"tags":[]}` clears tags, and `{}` leaves the record unchanged. Shop and product names require 2–100 trimmed characters; descriptions require 5–1000; emails must be valid and at most 254 characters; tags allow 0–10 entries of 1–40 trimmed characters. IDs must be positive.

Successful creates return 201; reads and updates return 200. Invalid requests return 400, missing profiles, products, or owners return 404, and duplicate contact emails return 409. Emails are stored in lowercase and protected by a database unique constraint, so duplicates differing only by case also conflict.

## Sample walkthrough

1. Create Clay Studio using the first JSON example and note its returned `id`.
2. Create Glazed tea mug using that ID as `ownerId`.
3. Search `/api/profiles/search?tag=CeRaMiCs` and `/api/listings/search?tag=DRINKWARE`.
4. Retrieve both records by ID and list the product at `/api/listings/by-owner/{ownerId}`.

Import [the Postman collection](postman/MakerHub-Lab02.postman_collection.json), set `baseUrl` if needed, and run its requests in order against a fresh database. It captures `sellerId` and `productId` from create responses and checks expected statuses.

## Verification

The integration suite executed 11 tests with 11 passing and 0 failures or errors. It covers all 13 routes, DTO responses, create/replace/patch behavior, search, owner filtering, invalid requests, missing records, duplicate email, and database uniqueness. A packaged application was started, given a seller and product, stopped, and restarted against the same file based H2 database; both records, tags, and ownership remained available.

## Author

Hitesh Sinha — [MakerHub on GitHub](https://github.com/HITESH-235/MakerHub).
