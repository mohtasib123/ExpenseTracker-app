# Personal Expense Tracker (Android)

An Android app for recording personal expenses, grouping them by category, and tracking monthly budgets.
Built for Project Check-in 3 (database course).

## Tech stack

* Kotlin, Jetpack Compose (UI)
* MVVM: ViewModel with StateFlow
* Room ORM on top of SQLite (KSP)
* Kotlin coroutines and Flow

## Database (same schema as Check-in 2, 3NF)

* `Category` (category\_id PK, category\_name UNIQUE)
* `Expense` (expense\_id PK, category\_id FK, amount, expense\_date, description)
* `Budget` (budget\_id PK, category\_id FK, month, year, budget\_amount; UNIQUE on category\_id + month + year)

Foreign keys use `ON DELETE RESTRICT`. The exported Room schema is in `app/schemas/`.

## Project structure

* `app/src/main/.../data/` : Room entities, DAOs, database, repository
* `app/src/main/.../domain/ExpenseValidator.kt` : input validation
* `app/src/main/.../ui/` : ViewModel and Compose screen
* `app/src/test/` : unit tests for the validator (17 tests)
* `app/src/androidTest/` : DAO tests (9 tests)
* `app/schemas/` : Room exported schema (`1.json`)
* `docs/` : Check-in 3 report

## Validation (layered)

1. Decimal keypad on the amount field
2. `ExpenseValidator` checks category, amount, date and description before anything reaches the database
3. The repository only accepts a validated expense and catches SQLite constraint errors
4. SQLite constraints (PK, FK, NOT NULL, UNIQUE) and triggers

Room cannot declare CHECK constraints, so the amount and budget rules from Check-in 2 are recreated as SQLite triggers (see `INTEGRITY\_SQL` in `AppDatabase.kt`). This is the abstraction roadblock described in the report.

## Run it

1. Open the project in Android Studio.
2. Let Gradle sync finish.
3. Run on an emulator or a connected Android device (minSdk 26).

To run the unit tests: right-click `app/src/test` and choose Run Tests.

## Demo video

https://drive.google.com/drive/folders/1k46ta\_x863NlZZxjUHw0oQDAbBh8waa1

## Author

Mohtasibuddin Mohammed

