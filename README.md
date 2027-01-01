# MakerHub — Independent Makers Marketplace

**Author:** Hitesh Sinha

**Assignment:** Spring Boot Lab 03

**Repository:** https://github.com/HITESH-235/MakerHub

MakerHub is a REST API for independent sellers and their product listings. It stores seller profiles, products, tags, and product ownership in a relational database.

## Technology and structure

Java 21 target, Spring Boot 3.5.16, Spring Web, Spring Data JPA, Jakarta Bean Validation, Maven, and H2. The `controller` package binds HTTP requests, `service` applies business rules and maps DTOs, `repository` runs JPA queries, `entity` defines stored data, and `dto` defines the API contract. A `Product` has a required many-to-one relationship to a `SellerProfile`; one seller can own many products.

## Run and test

Install a JDK 21 or newer. From the project root:

```bash
./mvnw clean verify
./mvnw spring-boot:run
```

The API runs at `http://localhost:8080`. The main application uses the file based H2 database at `./data/makerhub`. Records survive application restarts. Automated tests override that URL with an isolated in-memory H2 database. `data/` and `target/` are ignored by Git. To start with a fresh local database, stop the application and remove the `data/` directory.

## API

All collection routes accept `page` (default 0, minimum 0) and `size` (default 10, range 1–100). They return `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, and `last`. Empty result pages report zero totals and set both flags to true. Filtering and pagination run in the database; tag queries use distinct entity results and distinct counts, sorted by ID ascending.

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

Searches match complete tags without regard to case and return each matching record once.

## Requests and DTOs

Create a seller with `POST /api/profiles` (trimmed names are 2–100 characters; descriptions 5–1000; email at most 254; tags 0–10 values of 1–40 characters):

```json
{"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}
```

The response adds the generated `id` and returns HTTP 201. Use that ID as `ownerId` when creating a product with `POST /api/listings`:

```json
{"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":1}
```

Replace `1` with the actual seller ID. Product responses include `id`, `name`, `description`, `tags`, and `ownerId`. Seller responses include `id`, `shopName`, `email`, `description`, and `tags`. Request DTOs omit generated IDs. The API never returns persistence entities directly.

`PUT` requires every editable field and replaces their values while keeping the generated ID. `PATCH` changes only fields present in the JSON object. Explicit `null` for any field is rejected with HTTP 400; `{"tags":[]}` clears tags, and `{}` leaves the record unchanged. Shop and product names require 2–100 trimmed characters; descriptions require 5–1000; emails must be valid and at most 254 characters; tags allow 0–10 entries of 1–40 trimmed characters. IDs must be positive.

Successful creates return 201; reads and updates return 200. Invalid requests return 400, missing profiles, products, or owners return 404, and duplicate contact emails return 409. Errors use `{status, message, path, errors}`. Validation errors include field names; other errors have an empty `errors` object. Unexpected errors return a safe 500 message and are logged server side. Unsupported methods and media types retain 405 and 415. Emails are normalized to lowercase and protected by a database unique constraint, so duplicates differing only by case also conflict.

## Sample walkthrough

1. Create Clay Studio using the first JSON example and note its returned `id`.
2. Create Glazed tea mug using that ID as `ownerId`.
3. Search `/api/profiles/search?tag=CeRaMiCs` and `/api/listings/search?tag=DRINKWARE`.
4. Retrieve both records by ID and list the product at `/api/listings/by-owner/{ownerId}`.

Import [the Lab 03 Postman collection](postman/MakerHub-Lab03.postman_collection.json), set `baseUrl` if needed, and run its requests in order. It generates a new seller email and captures `sellerId` and `productId`; the Lab 02 checkpoint collection remains at [MakerHub-Lab02.postman_collection.json](postman/MakerHub-Lab02.postman_collection.json).

## Verification

The integration suite executed 26 tests with 26 passing and 0 failures or errors. Coverage includes all 13 routes, all five paginated routes, validation boundaries, PATCH behavior, database pagination, distinct counts, framework 405/415 responses, and safe unexpected errors. The 31-request Postman collection passed all 31 assertions twice in sequence. The packaged app was started, given a seller and product, stopped, and restarted against the same file based H2 database; records, tags, and ownership remained available.

## Submission checkpoints

The Lab 02 submission remains at commit `200a7c5fd9a513c4a95bb09f305d18410337ea83`, tagged `lab02-submission`. Lab 03 extends that history with new commits; its submission hash and tag are recorded after verification.

## Author

Hitesh Sinha — [MakerHub on GitHub](https://github.com/HITESH-235/MakerHub).
