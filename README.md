# Car Rental System — Object-Oriented Database (IS421)

A **Car Rental System** built in **Java** with **JPA** (`javax.persistence`) on top of
**ObjectDB 2.9.6**, an object-oriented database. The project demonstrates persistent
object graphs, entity relationships, CRUD operations, and the full set of required JPQL
query forms, with both a console demo and a Swing GUI.

Repository: <https://github.com/ahmedmohamad5596/IS421-CarRental-ODB>

## Course information

| | |
|---|---|
| **Course** | IS421 — Object Oriented Database |
| **Doctor** | Dr. Ahmed Saeed |
| **T.A.** | Eman Rady, Shahd Mostafa |

## Team members

- Mahmoud Ewide Abdeen - 90115 (G2)
- Fareid Hamed Abdullah - 105666 (G2)
- Ahmed Mohamed Salem Abd El-Hamed - 91698 (G1)

## Overview

The system manages branches, cars, customers, and rentals. Objects are stored directly
in an ObjectDB database file, so relationships are real references between persistent
objects rather than foreign-key joins in a relational schema.

Two entry points are provided:

- `carrental_odb.Main` — console demo that resets the database, seeds sample data, and
  exercises every CRUD operation and every required query type.
- `carrental_odb.CarRentalGUI` — Swing front end with five tabs: **Branches**, **Cars**,
  **Customers**, **Rentals**, and **Search / Queries**.

## Repository QR

Scan to open the GitHub repository:

![QR code for the repository](docs/qr_github.png)

<https://github.com/ahmedmohamad5596/IS421-CarRental-ODB>

## Features

- Four persistent entities: `Branch`, `Car`, `Customer`, `Rental`.
- One-to-many and many-to-one relationships with cascade and orphan removal.
- Complete CRUD through `CarRentalDAO`, one transaction per operation
  (commit on success, rollback on failure, `EntityManager` always closed).
- Partial updates: only non-null fields of the supplied patch object are applied.
- JPQL coverage: untyped query with casting, `TypedQuery`, three `@NamedQuery`
  definitions, named parameter (`:price`), ordinal parameter (`?1`), aggregates
  (`COUNT`, `SUM`, `AVG`, `MIN`, `MAX`), `GROUP BY`, explicit `JOIN`, and relationship
  navigation in a `WHERE` clause.
- Safe re-run: the demo deletes `carrental.odb` (and the temporary recovery file
  `carrental.odb$`) before opening the database, so it can be executed repeatedly.
- Persistence: data is written to `carrental.odb` in the project root and survives
  across program runs.

## Data model

```mermaid
erDiagram
    BRANCH ||--o{ CAR : "has"
    CUSTOMER ||--o{ RENTAL : "makes"
    CAR ||--o{ RENTAL : "is rented in"
```

| Entity | Key fields | Relationships |
|---|---|---|
| `Branch` | `id`, `name`, `city`, `phone` | `cars` — `@OneToMany(mappedBy="branch")` |
| `Car` | `id`, `brand`, `model`, `plateNumber`, `manufactureYear`, `dailyPrice`, `available` | `branch` — `@ManyToOne` (`branch_id`); `rentals` — `@OneToMany(mappedBy="car")` |
| `Customer` | `id`, `name`, `email`, `phone`, `licenseNumber` | `rentals` — `@OneToMany(mappedBy="customer")` |
| `Rental` | `id`, `startDate`, `endDate`, `totalCost` | `customer` — `@ManyToOne` (`customer_id`); `car` — `@ManyToOne` (`car_id`) |

`Rental` is the association between a `Customer` and a `Car`. The `@OneToMany` sides use
`cascade = CascadeType.ALL` and `orphanRemoval = true`. Numeric and boolean fields use
wrapper types (`Integer`, `Double`, `Boolean`) so they can be `null`.

`Car` also declares three named queries:

- `Car.findAll` — `SELECT c FROM Car c`
- `Car.findByBrand` — `SELECT c FROM Car c WHERE c.brand = :brand`
- `Car.findAvailable` — `SELECT c FROM Car c WHERE c.available = true`

## Project structure

```
IS421-CarRental-ODB/
├── src/carrental_odb/
│   ├── Branch.java             # Entity: branch
│   ├── Car.java                # Entity: car (+ 3 @NamedQuery definitions)
│   ├── Customer.java           # Entity: customer
│   ├── Rental.java             # Entity: rental (customer <-> car)
│   ├── CarRentalDAO.java       # CRUD + transaction helper
│   ├── CarRentalQueries.java   # All required JPQL queries
│   ├── Main.java               # Console demo entry point
│   └── CarRentalGUI.java       # Swing GUI entry point
├── lib/
│   ├── objectdb.jar                     # ObjectDB 2.9.6 (JPA provider)
│   └── javax.persistence-api-2.2.jar    # JPA 2.2 API (javax.persistence)
├── docs/
│   ├── qr_github.png           # QR code for the repository URL
│   └── screenshots/            # GUI screenshots used in this README
├── bin/                        # Compiled classes (generated, not committed)
├── carrental.odb               # ObjectDB database file (generated at run time)
└── README.md
```

## Requirements

- **JDK 11 or newer** (developed and tested with JDK 21, compiled with `--release 11`).
- The two JAR files in `lib/`. No Maven/Gradle or internet connection is required.
- Any IDE is optional; Eclipse instructions are below.

> `objectdb.jar` is the JPA **provider** and does not contain the JPA API classes, so
> `lib/javax.persistence-api-2.2.jar` must also be on the classpath. This project uses
> the classic `javax.persistence` namespace (JPA 2.2), not `jakarta.persistence`.

## Build and run (command line)

Run all commands from the project root.

### Linux / macOS

```bash
# Compile
javac --release 11 -Xlint:all \
  -cp "lib/objectdb.jar:lib/javax.persistence-api-2.2.jar" \
  -d bin src/carrental_odb/*.java

# Console demo (resets and seeds the database, then runs all queries)
java -cp "bin:lib/objectdb.jar:lib/javax.persistence-api-2.2.jar" carrental_odb.Main

# Swing GUI
java -cp "bin:lib/objectdb.jar:lib/javax.persistence-api-2.2.jar" carrental_odb.CarRentalGUI
```

### Windows

Use `;` as the classpath separator:

```bat
javac --release 11 -cp "lib/objectdb.jar;lib\javax.persistence-api-2.2.jar" -d bin src\carrental_odb\*.java

java -cp "bin;lib\objectdb.jar;lib\javax.persistence-api-2.2.jar" carrental_odb.Main

java -cp "bin;lib\objectdb.jar;lib\javax.persistence-api-2.2.jar" carrental_odb.CarRentalGUI
```

The console demo ends with:

```
==================================================
 DEMO COMPLETED SUCCESSFULLY
 Database file: carrental.odb
==================================================
```

## Build and run in Eclipse

1. **Create the project**: `File > New > Java Project`, name it `IS421-CarRental-ODB`,
   and set its location to this repository folder (or create the project elsewhere and
   copy `src` and `lib` into it).
2. **Add the libraries**: right-click the project → `Build Path > Configure Build Path…`
   → `Libraries` tab → `Add External JARs…` → select both
   `lib/objectdb.jar` and `lib/javax.persistence-api-2.2.jar`.
3. **Set the compiler level**: `Project > Properties > Java Compiler` → set the compiler
   compliance level to **11** or newer.
4. **Run the demo**: right-click `src/carrental_odb/Main.java` →
   `Run As > Java Application`.
5. **Run the GUI**: right-click `src/carrental_odb/CarRentalGUI.java` →
   `Run As > Java Application`.

The `carrental.odb` database file is created in the project root (the Eclipse working
directory). Delete it, or run `Main` again, to start from fresh sample data.

## Sample data

`Main` creates the following dataset before running the demo operations:

**Branches**

| # | Name | City | Phone |
|---|---|---|---|
| 1 | Downtown Branch | Cairo | 0100-111-2222 |
| 2 | Airport Branch | Giza | 0100-333-4444 |
| 3 | Marina Branch | Alexandria | 0100-555-6666 |

**Cars**

| Brand | Model | Plate | Year | Daily price | Available | Branch |
|---|---|---|---|---|---|---|
| Toyota | Corolla | ABC-123 | 2020 | 50.0 | true | Downtown |
| Honda | Civic | XYZ-789 | 2019 | 55.0 | true | Downtown |
| BMW | X5 | BMW-001 | 2021 | 120.0 | true | Airport |
| Tesla | Model 3 | TSLA-01 | 2022 | 150.0 | false | Airport |
| Nissan | Sunny | NSR-55 | 2018 | 40.0 | true | Marina |
| Hyundai | Elantra | HYD-77 | 2020 | 60.0 | true | Marina |

**Customers**: Ali Hassan (`LIC-1001`), Sara Adel (`LIC-1002`), Omar Nabil (`LIC-1003`).

**Rentals**: four rentals linking the customers and cars above. When a rental is created
without a total cost, `CarRentalDAO` computes it from the rental days and the car's daily
price.

The demo then applies partial updates, creates and deletes a temporary record set, and
runs the query suite. The database therefore contains the seeded data plus those updates
after a run.

## Query coverage

| JPQL feature | Where |
|---|---|
| Untyped query + casting | `CarRentalQueries.untypedQueryWithCasting()` |
| `TypedQuery` | `CarRentalQueries.typedQuery()` |
| `@NamedQuery` (`findAll`, `findByBrand`, `findAvailable`) | `CarRentalQueries.namedFindAll()`, `namedFindByBrand()`, `namedFindAvailable()` |
| Named parameter `:price` | `findCarsUnderPrice(double)` |
| Ordinal parameter `?1` | `findCarsByCity(String)` |
| Aggregates `COUNT/SUM/AVG/MIN/MAX` | `countCars()`, `totalRevenue()`, `averageDailyPrice()`, `minDailyPrice()`, `maxDailyPrice()` |
| `GROUP BY` | `carsPerBranch()` |
| Explicit `JOIN` over a relationship | `findCarsRentedByCustomer(Long)` |
| Relationship navigation in `WHERE` | `findRentalsByBranch(Long)` |

## Screenshots

**Branches**

![Branches tab](docs/screenshots/01-branches.png)

**Cars**

![Cars tab](docs/screenshots/02-cars.png)

**Customers**

![Customers tab](docs/screenshots/03-customers.png)

**Rentals**

![Rentals tab](docs/screenshots/04-rentals.png)

**Search / Queries**

![Search and queries tab](docs/screenshots/05-queries.png)

## Demo output (summary)

`Main` prints numbered sections covering: database reset, sample data creation, retrieve
by id, list all entities, partial updates, create + delete of a temporary record set, and
every query type listed above. Aggregate values printed after the demo's partial updates
are:

```
COUNT cars          = 6
SUM rental revenue  = 1095.0
AVG daily price     = 79.5
MIN daily price     = 40.0
MAX daily price     = 150.0
```

(The updates raise the Corolla's daily price from 50.0 to 52.0 and rental `r2`'s total
cost to 400.0, which is why the average and revenue differ from the raw seed values.)

## Design notes

- **Transactions**: `CarRentalDAO.execute(...)` wraps each operation in one transaction,
  rolls back on exception, and always closes the `EntityManager`.
- **Partial updates**: `updateBranch/updateCar/updateCustomer/updateRental` apply only
  non-null fields from the patch object. `Boolean false` and numeric `0` are non-null and
  are applied; use `null` to leave a field unchanged.
- **Safe reset**: `Main.resetDatabaseFile(...)` removes both `carrental.odb` and the
  ObjectDB recovery file `carrental.odb$`. This avoids the
  `Recovery file ... does not match db file` error after an interrupted run.
- **Clean shutdown**: the GUI closes the `EntityManagerFactory` on window close and via a
  JVM shutdown hook, so the database is left in a clean state.
- **Embedded mode**: ObjectDB opens `carrental.odb` directly in the JVM. Do not run the
  console demo and the GUI at the same time, because each process opens the same file.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `package javax.persistence does not exist` | Add `lib/javax.persistence-api-2.2.jar` to the classpath. |
| `Recovery file '...carrental.odb$' does not match db file` | Run `Main` (it deletes both files) or delete `carrental.odb` and `carrental.odb$`. |
| `Database ... is already in use` / file lock error | Close the other Java process (GUI or demo) using the same database. |
| Changes do not appear | Make sure both programs run from the same working directory; the database file is relative (`carrental.odb`). |
| GUI does not start in a headless environment | Run it on a desktop session; a graphical display is required. |

## Notes

This repository is an academic project for **IS421 — Object Oriented Database**. The
committed `lib/` JARs are required to build and run without downloading dependencies.
