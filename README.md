# 📚 ShelfWise — Library Management System in Java

A console library system that applies the main ideas from **23CSE111 Object Oriented Programming**:
abstract classes, interfaces, inheritance, polymorphism, encapsulation, custom exceptions, generics,
the collections framework, lambdas/streams, and file streams.

Students and faculty borrow **books, magazines and DVDs**. The system enforces each member type's limit,
calculates fines for late returns, keeps a **reservation queue** when all copies are out, holds a returned copy
for the next person in line, and saves everything to CSV files.

```
=============== ShelfWise Library ===============
 1. List catalogue          8. Return item
 2. Search                  9. Reserve item
 3. Add item               10. Member history
 4. List members           11. Overdue report
 5. Add member             12. Most borrowed
 6. Issue item             13. Statistics
 7. Loans of a member       0. Save and exit
```

## Run it

Needs **Java 17 or newer** (uses records, switch expressions and pattern matching).

```bash
./run.sh          # Linux / macOS / Git Bash
./run.sh test     # run the 44 tests
```
```bat
run.bat           :: Windows
run.bat test
```
The first run loads sample data (CSE textbooks plus 7 members). Choosing **0** saves everything to `data/*.csv`.

## Class diagram

```mermaid
classDiagram
    class Identifiable~ID~ {
        <<interface>>
        +getId() ID
    }
    class LibraryItem {
        <<abstract>>
        -String id
        -String title
        -int totalCopies
        -int availableCopies
        +getLoanDays()* int
        +getType()* String
        +getDetails()* String
        +describe() String
        +checkOut()
        +checkIn()
        +compareTo(LibraryItem) int
    }
    class Reservable {
        <<interface>>
        +holdDays() int
    }
    class Book {
        -String author
        -String isbn
        -String subject
        +getLoanDays() int
    }
    class Magazine {
        -int issueNumber
        +getLoanDays() int
    }
    class DVD {
        -int minutes
        +getLoanDays() int
        +holdDays() int
    }

    class Member {
        <<abstract>>
        -String id
        -String name
        -String email
        +maxLoans()* int
        +finePerDay()* double
    }
    class StudentMember {
        -int year
        +maxLoans() int
        +finePerDay() double
    }
    class FacultyMember {
        -String department
        +maxLoans() int
        +finePerDay() double
    }
    class Loan {
        -LocalDate issued
        -LocalDate due
        -LocalDate returned
        -double finePaid
        +daysOverdue(LocalDate) long
        +close(LocalDate, double)
    }

    class Repository~T,ID~ {
        <<interface>>
        +save(T)
        +findById(ID) Optional~T~
        +findAll() Collection~T~
        +where(Predicate) List~T~
    }
    class InMemoryRepository~T,ID~
    class FinePolicy {
        <<interface>>
        +fineFor(Loan, Member, LocalDate) double
    }
    class Library {
        +issue(itemId, memberId) Loan
        +returnItem(loanId) double
        +reserve(itemId, memberId) int
        +itemsOfType(Class~T~) List~T~
        +saveTo(Path)
        +loadFrom(Path)
    }

    Identifiable <|.. LibraryItem
    Identifiable <|.. Member
    Identifiable <|.. Loan
    LibraryItem <|-- Book
    LibraryItem <|-- Magazine
    LibraryItem <|-- DVD
    Reservable <|.. Book
    Reservable <|.. DVD
    Member <|-- StudentMember
    Member <|-- FacultyMember
    Repository <|.. InMemoryRepository
    Library o-- Repository
    Library --> FinePolicy
    Library ..> Loan : creates
```

## OOP concepts: where to find them

| Concept | Where |
|---|---|
| **Abstract class + abstract methods** | `LibraryItem` (`getLoanDays`, `getType`, `getDetails`), `Member` (`maxLoans`, `finePerDay`) |
| **Inheritance** | `Book`, `Magazine`, `DVD` extend `LibraryItem`; `StudentMember`, `FacultyMember` extend `Member` |
| **Polymorphism** | `item.getLoanDays()` returns 14, 7 or 3 days depending on the object; `member.maxLoans()` decides the limit |
| **Interface + default method** | `Reservable.holdDays()` (DVD overrides it), `Repository.where()` / `exists()` |
| **Template method** | `LibraryItem.describe()` is `final` and builds one layout from the parts each subclass provides |
| **Encapsulation** | all fields `private`; available copies change only through `checkOut()`/`checkIn()`, which can't go below 0 or above the total |
| **Generics** | `Repository<T extends Identifiable<ID>, ID>`, `InMemoryRepository<T, ID>`, the generic method `<T extends LibraryItem> List<T> itemsOfType(Class<T>)`, the wildcard `List<? extends LibraryItem>` in the UI |
| **Custom exceptions** | checked hierarchy: `LibraryException` → `NotFoundException`, `ItemUnavailableException` (knows if reserving is allowed), `LimitExceededException`, `UnpaidFinesException` |
| **Collections** | `LinkedHashMap` (repository), `ArrayDeque` (reservation queue, FIFO), `TreeMap` (sorted report), `List`, `Optional` |
| **Comparable / Comparator** | items sort by title (`compareTo`); reports use `Comparator.comparing(...).reversed()` |
| **Lambdas, streams, collectors** | `groupingBy` + `counting()` for "most borrowed", `summingLong` for copies by type, `filter/sorted/collect` everywhere |
| **Strategy pattern + functional interface** | `FinePolicy`: the standard policy caps fines at Rs.200; tests swap in `(loan, member, today) -> 0` |
| **File streams** | `Csv.java`: `BufferedWriter`/`BufferedReader` in try-with-resources, proper CSV quoting |
| **Records, switch expressions, pattern matching** | `record Hold`, `switch (type) { case "Book" -> ... }`, `if (item instanceof Book b)` |
| **Dependency injection for testing** | `Library(Clock clock)`: tests move the clock forward 20 days to check fines |

## Rules the system enforces

- Students can borrow **3** items and pay **Rs.2/day** when late. Faculty can borrow **10** and pay **Rs.1/day**. Fines are capped at **Rs.200**.
- Loan period: Book 14 days, DVD 7 days, Magazine 3 days.
- A member with an **overdue** item can't borrow anything new.
- A member can't borrow two copies of the same title.
- Books and DVDs can be **reserved** when no copy is free; magazines can't.
- When a reserved item is returned, the copy is **held** for the first person in the queue (3 days for books, 1 day for DVDs). Nobody else can take it until the hold expires.

## Project structure

```
ShelfWise/
├── src/com/shelfwise/
│   ├── model/       LibraryItem, Book, Magazine, DVD, Reservable, Member, StudentMember, FacultyMember, Loan, Identifiable
│   ├── exception/   LibraryException and 4 subclasses
│   ├── repo/        Repository<T,ID>, InMemoryRepository, Csv
│   ├── service/     Library (all rules), FinePolicy
│   └── ui/          ConsoleApp (menu), SampleData
├── test/com/shelfwise/LibraryTest.java   (44 checks, own mini test runner + fake clock)
├── run.sh / run.bat
└── data/            created on save: items.csv, members.csv, loans.csv, reservations.csv, holds.csv
```
