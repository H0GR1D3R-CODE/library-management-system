# Library Management System

A console-based Library Management System built in Java with JDBC and SQLite. It manages books, members, and borrowing transactions for a small library, including due dates and automatic late-fine calculation.

## Features

- Add, update, remove, and search books (by title, author, or category)
- Register and list library members
- Issue a book to a member with an automatic 14-day due date
- Return a book with automatic late fine calculation (Rs. 5/day overdue)
- View all currently overdue books
- View a member's complete borrowing history
- Input validation on all console prompts (no crashing on bad input)
- Data persisted locally in a SQLite database file (`library.db`), created automatically on first run

## Tech Stack

- Java 17
- JDBC (`java.sql`)
- SQLite via [sqlite-jdbc](https://github.com/xerial/sqlite-jdbc)
- Maven for build/dependency management
- JUnit 5 for unit tests

## Screenshots

No screenshots included here — run the app to see the console UI.

## Project Structure

```
library-management-system/
├── pom.xml
├── README.md
├── LICENSE
├── .gitignore
└── src/
    ├── main/
    │   └── java/com/library/
    │       ├── model/          # Book, Member, Transaction, TransactionStatus
    │       ├── dao/            # DatabaseManager, BookDAO, MemberDAO, TransactionDAO
    │       ├── service/        # LibraryService (business rules), FineCalculator, LibraryException
    │       └── app/            # Main (console menu / entry point)
    └── test/
        └── java/com/library/service/
            ├── FineCalculatorTest.java
            └── LibraryServiceTest.java
```

## Architecture

The project follows a simple layered structure:

- **model** – plain data classes for `Book`, `Member`, and `Transaction`.
- **dao** – handles all JDBC/SQL against SQLite. `DatabaseManager` opens the connection and creates the schema on startup; each DAO class owns one table.
- **service** – `LibraryService` contains all the business rules (checking availability before issuing a book, computing fines, validating input) and is the only layer the DAOs are called from. `FineCalculator` is a small pure-function class so the fine logic can be unit tested without a database.
- **app** – `Main` is a Scanner-based console menu that talks only to `LibraryService`.

## Setup & Run

### Prerequisites

- JDK 17 or newer
- Maven 3.6+

### Run directly with Maven

```bash
mvn compile exec:java
```

### Build a runnable jar and run it

```bash
mvn package
java -jar target/library-management-system.jar
```

The first run creates `library.db` in the project's working directory automatically — no manual database setup needed.

### Run the tests

```bash
mvn test
```

## Sample Workflow

1. Add a few books (option 1) and register a member (option 6).
2. Issue a book to the member (option 8) — note the transaction id printed.
3. List overdue books (option 10) once a due date has passed, or return the book (option 9) to see the fine calculation in action.
4. Check the member's borrowing history (option 11).

## What I Learned

Building this project helped me actually understand JDBC instead of just reading about it — things like using `PreparedStatement` to avoid SQL injection, `try-with-resources` for closing `ResultSet`s properly, and how `RETURN_GENERATED_KEYS` works when inserting a row. I also got to practice separating concerns into DAO/service/app layers instead of writing everything inside `main`, which made it a lot easier to write unit tests for the fine calculation and issue/return logic without needing a real database for every test (SQLite's in-memory mode was really handy for that).

## Future Improvements

- Add pagination for large book/member lists instead of printing everything at once
- Support reserving a book that's currently unavailable
- Export overdue reports or member history to CSV
- Add a simple GUI (JavaFX) instead of the console menu
- Track multiple physical copies individually (barcodes) instead of just a count
