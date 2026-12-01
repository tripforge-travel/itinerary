# itinerary

"My trips" for TripForge: each customer's trips and their items (flights, hotel stays, car rentals).
Built from the booking events; shows each item's current status from `flights`, `hotels` and `cars`.
Owned by the Customer team; runs in `tripforge-customer`. Java 21, Spring Boot 3.3.5.

## API

| Method | Path | |
|---|---|---|
| `GET` | `/trips?customerId=&page=0&size=20` | The customer's trips, newest booking first, as stored (no calls to other services). Returns `{trips, page, size, total}`; `size` is capped at `itinerary.trips.max-page-size`. |
| `GET` | `/trips/{id}` | One trip (id = booking id). Each item carries `currentStatus`, read from the inventory service. `404` if unknown. |

`currentStatus` comes from `GET {FLIGHTS|HOTELS|CARS}_URL/items/{itemId}`: `ACTIVE` when the inventory
service still returns the item (its items carry no status field; one would win if added), `NOT_FOUND` on a
404. If the lookup fails the item shows `UNKNOWN` and the page still loads. Items of a
cancelled trip show `CANCELLED` without a lookup.

## Events consumed (consumer group `itinerary`)

| Topic | Effect |
|---|---|
| `booking.confirmed` | Adds the trip (status `CONFIRMED`) or refreshes it. Never revives a cancelled trip. |
| `booking.cancelled` | Marks the trip `CANCELLED` (creates it if the confirmation has not arrived yet). |

Payload fields read: `bookingId`, `customerId`, `totalAmount` (or `total`/`amount`), `currency`,
`occurredAt`, `items[]` with `type` (`FLIGHT`/`HOTEL`/`CAR`, any case, singular or plural), `itemId`
(or `id`), `holdId`, `description`, `startsAt`/`endsAt`, `price`, `currency`. Other fields are ignored.
Both updates are idempotent, so redelivery is safe. An event that fails is tried again every 5 seconds until it
is applied, so no booking is missed.

## Data

DocumentDB database `itinerary`, collection `trips` (`_id` = booking id), index `{customerId: 1, bookedAt: -1}`
(created at startup by Spring Data).

## Configuration

| Key / env | Default | |
|---|---|---|
| `MONGO_URI`, `MONGO_USERNAME`, `MONGO_PASSWORD`, `MONGO_TLS_CA_FILE` | | As for every DocumentDB service; secret `tripforge/<env>/itinerary/mongo`. |
| `FLIGHTS_URL`, `HOTELS_URL`, `CARS_URL` | `http://localhost:808x` | Inventory services. |
| `KAFKA_BOOTSTRAP` | `localhost:9092` | Set by the platform. |
| `itinerary.inventory.connect-timeout` / `read-timeout` | `2s` / `5s` | Status lookups. |
| `itinerary.trips.default-page-size` / `max-page-size` | `20` / `100` | |

## Build and deploy

`mvn -B -ntp verify` (JDK 21) builds `target/app.jar`. Deployed with the platform chart and
`deploy/values*.yaml`. Actuator: `health` (liveness/readiness), `info`, `env`, `prometheus`.
