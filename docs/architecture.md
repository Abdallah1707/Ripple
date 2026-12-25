# Ripple — Architecture

> How Ripple is organised, why, and how one user action travels through the code.
> Read this before writing code for any section. If your change makes something here untrue, update it in the same change.

Related: [class-diagram.md](class-diagram.md) (classes and pattern diagrams) · [README](../README.md) (how to run, grading items, client requirements)

---

## 1. Technology

| Choice | Why |
|---|---|
| **Java 21** | Same language as the course labs, so the pattern code looks like the lecture examples. |
| **Swing** (built into the JDK) | Desktop UI with no extra install. Each screen is a `JPanel`, which maps cleanly to an MVC *View*. |
| **FlatLaf** | A modern look for Swing that is the same on Windows and Linux. Used only by `Main` and the `view` package. |
| **SQLite** via `sqlite-jdbc` | A single file database (`data/ripple.db`). No server to install, works on Windows and Linux. |
| **Plain JDBC** (no ORM) | Every SQL statement is visible in one layer, which makes the Model easy to explain. |
| **Maven** | Standard build: `mvn test`, `mvn compile exec:java`, `mvn package`. |
| **JUnit 5** | Tests for business rules and for each pattern. |

Only three libraries are used: `sqlite-jdbc` (the database driver), `flatlaf` (the look of the UI) and `junit-jupiter` (tests only).

---

## 2. MVC with a thin service layer

```mermaid
flowchart LR
    U([User]) --> V
    subgraph View["View — com.ripple.view"]
        V[Swing panels<br/>DashboardPanel, DonationsPanel, ...]
    end
    subgraph Controller["Controller — com.ripple.controller"]
        C[DonationController<br/>LookupController, ...]
    end
    subgraph Model["Model"]
        S[Services<br/>com.ripple.service]
        P[Pattern packages<br/>factory · observer · receipt · extras · communication · logging<br/>proxy · command · document · state · facade]
        R[Repositories<br/>com.ripple.repository]
        E[Entities<br/>com.ripple.model]
    end
    DB[(SQLite<br/>data/ripple.db)]
    V -- "calls with form values" --> C
    C -- "returns Result / data" --> V
    C --> S
    C --> P
    C --> R
    S --> P
    S --> R
    P --> R
    R --> DB
    S -. uses .-> E
    R -. creates .-> E
    C -. returns .-> E
```

### Responsibilities and rules

| Layer | Package | Does | Never does |
|---|---|---|---|
| **View** | `view` | Builds widgets, reads form fields, calls one controller method, shows the returned data or `Result` message. | SQL, validation rules, creating domain objects with business meaning, talking to repositories. |
| **Controller** | `controller` | Converts UI strings into typed values, calls the right service or repository, catches `ValidationException` and returns a `Result`. | Build widgets, write SQL. |
| **Service** (Model) | `service` | Business rules: lookup uniqueness and in-use checks, donor validation, recording donations, saving events, notifying observers, login and user rules, distributions, volunteer hours and reminders. | Know about Swing. |
| **Pattern packages** (Model) | `factory`, `observer`, `receipt`, `extras`, `communication`, `logging`, `proxy`, `command`, `document`, `state`, `facade` | The eleven design patterns: five from Phase 1 (Decorator twice: receipts and donation extras) and six from Phase 2 (Adapter is in `communication`). | Know about Swing. |
| **Repository** (Model) | `repository` | The **only** place with SQL. Turns rows into entities and back. | Business rules. |
| **Entity** (Model) | `model` | Domain data and small behaviour (`Donation.getValue()`, `getReceiptNumber()`). | Know about the database or the UI. |

**Why a service layer?** Rules like "no duplicate lookup names" must not live in a button handler (view) and should not be repeated in every controller. Services are added **only** where there are real rules: `LookupService`, `DonationService`, `EventService`, `VolunteerService`, `DistributionService`, `ReminderService`, `UserService` and `AuthenticationService`. Simple CRUD (adding and editing volunteers and beneficiaries) goes controller → repository directly, with shared input checks in `InputValidator`. The Events screen saves events through `EventService` and reads attendees and volunteers from the repositories.

**How separation is checked:** no class in `com.ripple.view` imports `java.sql` or `com.ripple.repository`. `ArchitectureRulesTest` checks this on every `mvn test`, and you can also run this grep, which must print nothing:

```bash
grep -rlE "import (java\.sql|com\.ripple\.repository)" src/main/java/com/ripple/view
```

---

## 3. Packages

```mermaid
flowchart TD
    view --> controller
    controller --> service
    controller --> command
    controller --> facade
    controller --> document
    controller --> state
    controller --> receipt
    controller --> extras
    controller --> factory
    controller --> observer
    controller --> communication
    controller --> repository
    proxy --> service
    command --> service
    service --> state
    service --> document
    service --> factory
    service --> observer
    service --> receipt
    service --> extras
    service --> communication
    service --> repository
    facade --> repository
    observer --> receipt
    observer --> communication
    observer --> repository
    receipt --> document
    communication --> repository
    repository --> factory
    repository --> extras
    repository --> communication
```

To keep the picture readable, these links are left out:
- `app` creates the objects, so it uses almost every package.
- Almost every package uses the entities in `model`.
- Several packages use the `logging` Singleton.
- `factory`, `communication`, `payment` and `state` use small helpers from `service` (`InputValidator`, `ValidationException`).
- `view` reads these types from pattern packages: `ImpactReport` from `facade`, `MessageLogEntry` from `communication`, and `Payment` and `PaymentMethod` from `payment`.

`controller` never uses `proxy`: `UserController` only knows the `UserManagement` interface, and `Main` gives it the proxy.

| Package | Purpose |
|---|---|
| `com.ripple.app` | `Main` — the **composition root**: builds every object once and wires them together. It is described here and not drawn in the class diagram (common-mistakes rule 8: no "system" class). |
| `com.ripple.model` | Entities (the `Person` hierarchy: `Donor`, `Volunteer`, `Attendee`, `Beneficiary`; the `Donation` hierarchy; `Event`, `Distribution`, `VolunteerHours`, `User`, ...), lookup entities, enums, the `Contactable` interface. |
| `com.ripple.factory` | **Factory Method**: abstract creator `DonationFactory`, the four concrete creators (`CashDonationFactory`, `OnlineDonationFactory`, `InKindDonationFactory`, `ChequeDonationFactory`), `DonationRequest`. |
| `com.ripple.observer` | **Observer**: `DonationSubject`, `DonationObserver` and three concrete observers; `EventSubject`, `EventObserver` and `AttendeeNotificationObserver` for event changes. |
| `com.ripple.receipt` | **Decorator**: `Receipt`, `BasicReceipt`, `ReceiptDecorator` and two decorators. Also `TaxStatement`, a donor's yearly tax document (a **Template Method** subclass). |
| `com.ripple.extras` | **Decorator** on the donation itself: `DonationDecorator` and `UrgentDonation`, `GiftDonation`, `AnonymousDonation`; `DonationOptions` applies them. |
| `com.ripple.communication` | **Strategy**: `CommunicationStrategy`, `EmailStrategy`, `SmsStrategy`, `SocialMediaStrategy`, context `CommunicationService`. **Adapter**: `WhatsAppAdapter` makes `WhatsAppGateway` work as a strategy. |
| `com.ripple.payment` | **Payment module**, using **Adapter**: `PaymentProcessor`, `CardPaymentAdapter` around `CardGateway`, `WalletPaymentAdapter` around `WalletGateway`, and the payment records and enums. |
| `com.ripple.logging` | **Singleton**: `ApplicationLogger`. |
| `com.ripple.proxy` | **Proxy**: `UserManagementProxy`, which only lets an Admin manage users. The interface `UserManagement` and the real `UserService` are in `service`. |
| `com.ripple.command` | **Command**: `Command`, `RecordDistributionCommand`, `RemoveDistributionCommand`, and the invoker `CommandHistory` with undo and redo. |
| `com.ripple.document` | **Template Method**: `OrganizationDocument` and `VolunteerCertificate`. |
| `com.ripple.state` | **State**: `EventState`, one class per event stage, and the context `EventLifecycle`. |
| `com.ripple.facade` | **Facade**: `ImpactReportFacade` and its result `ImpactReport`. |
| `com.ripple.repository` | `Database` and one repository per table group. |
| `com.ripple.service` | Business rules (`LookupService`, `DonationService`, `PaymentService`, `EventService`, `VolunteerService`, `DistributionService`, `ReminderService`), login and users (`Session`, `AuthenticationService`, `PasswordHasher`, `UserManagement`, `UserService`), `InputValidator`, `ValidationException`. |
| `com.ripple.controller` | One controller per screen, plus `DistributionController`, `LoginController`, `Result`, `ReportOutcome` and `DashboardSummary`. |
| `com.ripple.view` | `LoginDialog`, `MainFrame` (the control panel), one panel per screen, `StatusBar`, `Refreshable`. |

---

## 4. Composition root (object wiring)

`Main` creates everything once, in this order, and passes objects through constructors. Apart from the logger Singleton there is **no global state**, so every class can be tested with its own inputs.

1. `Database` (reads `RIPPLE_DB_PATH`, default `data/ripple.db`) → `initialize()` creates tables and seed data.
2. Login and users: `PasswordHasher`, `UserRepository`, `UserService` (adds the demo Admin when there are no users), one `Session`, and `LoginController`. `UserController` gets a `UserManagementProxy` around `UserService`, never the real service.
3. `LookupService` ×2. Then the donation creators, one `DonationFactory` subclass per method, in a `Map<DonationMethod, DonationFactory>`, and `DonationService`. The donation repository gets the same map, so it can rebuild donations from rows.
4. The other repositories and services: `EventService`, `DistributionService` and `VolunteerService`. `DistributionController` gets one `CommandHistory`, which keeps the undo and redo steps until the app closes. `PaymentService` gets one `PaymentProcessor` per payment method and the `DonationService`.
5. Strategies: one `CommunicationStrategy` per channel (Email, SMS, Social and WhatsApp). WhatsApp is `new WhatsAppAdapter(new WhatsAppGateway())`.
6. Observers. Attached to `DonationService`: `DonationLogObserver`, `ReceiptObserver`, `DonorNotificationObserver`. Attached to `EventService`: `AttendeeNotificationObserver` (Email then SMS).
7. The other controllers. `ReportController` gets the `ImpactReportFacade` and `session::isAdmin`.
8. On the Swing event thread: `LoginDialog` first. Closing it ends the app. After a login, `MainFrame` opens and each screen is plugged in with `frame.addScreen(...)`. Users and Reports are only added for an Admin.

`AttendeeNotificationObserver` and `ReminderService` each have their own `CommunicationService`, so they never change the channel chosen on the Communication screen.

`Main.java` groups these lines with `// Section N` comments for Phase 1 and `// Phase 2 - Section N` comments for Phase 2.

---

## 5. Request flows

### 5.1 Record a donation (uses Factory Method, Observer, Decorator, Strategy, Singleton)

```mermaid
sequenceDiagram
    actor Staff
    participant V as DonationsPanel (View)
    participant C as PaymentController + PaymentService
    participant S as DonationService (Subject)
    participant F as OnlineDonationFactory (creator)
    participant DR as DonationRepository
    participant LO as DonationLogObserver
    participant RO as ReceiptObserver
    participant NO as DonorNotificationObserver
    participant CS as CommunicationService
    participant ST as EmailStrategy / SmsStrategy / SocialMediaStrategy

    Staff->>V: fill form, click "Record donation"
    V->>C: PaymentController.payOnline(donorId, typeId, "500", CARD, ...)
    C->>C: PaymentService: check the donation, charge the card, save the payment
    C->>S: recordDonation(method, donorId, typeId, request, options)
    S->>S: factory = factories.get(ONLINE)
    S->>F: orderDonation(donor, type, request)
    F->>F: shared checks + time stamp, then createDonation(...)
    F-->>S: OnlineDonation (validated)
    S->>S: donation = options.decorate(base) (urgent / gift / anonymous, if ticked)
    S->>DR: insert(donation)
    DR-->>S: donation with id + createdAt
    S->>S: notifyObservers(donation)
    S->>LO: update(donation)
    LO->>LO: ApplicationLogger.getInstance().info(...)
    S->>RO: update(donation)
    RO->>RO: new ThankYouMessageDecorator(new BasicReceipt(d), name), wrapped in TaxInformationDecorator only if tax-deductible
    RO->>RO: receipt.render() → save to receipts table
    S->>NO: update(donation)
    NO->>CS: setStrategy(strategy for donor.preferredChannel)
    NO->>CS: send(donor, subject, body)
    CS->>ST: send(message)
    ST-->>CS: DeliveryResult SIMULATED
    CS->>CS: save to message_log
    S-->>C: donation
    C-->>V: Result.ok("Payment approved. Donation RCP-2026-0012 recorded")
    V->>Staff: green status message, table refreshed
```

Cash, in-kind and cheque donations skip the payment: `DonationController.recordDonation(...)` calls `DonationService` directly. If a payment is declined, no donation is recorded. If the donation can't be saved after the charge, `PaymentService` refunds it.

If the creator rejects the input (e.g. an amount of 0), it throws `ValidationException`; nothing is saved, no observer runs, and the controller returns `Result.fail(message)`.

### 5.2 Delete a lookup value that is in use (CR2)

```mermaid
sequenceDiagram
    actor Staff
    participant V as LookupTablePanel (View)
    participant C as LookupController
    participant S as LookupService
    participant R as DonationTypeRepository

    Staff->>V: select "Zakat", click Delete, confirm
    V->>C: delete(LookupKind.DONATION_TYPE, id)
    C->>S: delete(id)
    S->>R: countUsages(id)
    R-->>S: 3
    S-->>C: throws ValidationException("'Zakat' is used by 3 record(s) and cannot be deleted")
    C-->>V: Result.fail(message)
    V->>Staff: red status message, row stays
```

### 5.3 Open the Dashboard (uses Singleton)

```mermaid
sequenceDiagram
    actor Staff
    participant F as MainFrame
    participant V as DashboardPanel (View)
    participant C as DashboardController
    participant R as Repositories (donor, donation, volunteer, event, beneficiary)
    participant L as ApplicationLogger (Singleton)

    Staff->>F: click "Dashboard"
    F->>V: refresh()
    V->>C: getSummary()
    C->>R: count() / totalValue()
    R-->>C: numbers
    C->>L: getInstance().getRecentEntries(10)
    L-->>C: newest log lines
    C-->>V: DashboardSummary
    V->>Staff: cards and recent activity updated
```

`MainFrame` calls `refresh()` every time a `Refreshable` screen is opened, so the Dashboard always shows the current numbers. If the database cannot be read, the controller logs the error and returns zeros with an explanation instead of throwing to the view.

---

## 6. Data model

```mermaid
erDiagram
    DONATION_TYPES ||--o{ DONATIONS : "classifies"
    DONORS ||--o{ DONATIONS : "makes"
    DONATIONS ||--|| RECEIPTS : "has"
    EVENT_CATEGORIES ||--o{ EVENTS : "classifies"
    EVENTS ||--o{ ATTENDEES : "registers"
    EVENTS ||--o{ EVENT_VOLUNTEERS : ""
    VOLUNTEERS ||--o{ EVENT_VOLUNTEERS : ""
    VOLUNTEERS ||--o{ VOLUNTEER_HOURS : "works"
    EVENTS |o--o{ VOLUNTEER_HOURS : "optional"
    BENEFICIARIES ||--o{ DISTRIBUTIONS : "receives"

    DONATION_TYPES {
        INTEGER id PK
        TEXT name UK "COLLATE NOCASE"
        TEXT description
        INTEGER tax_deductible "0 or 1"
    }
    EVENT_CATEGORIES {
        INTEGER id PK
        TEXT name UK "COLLATE NOCASE"
        TEXT description
    }
    DONORS {
        INTEGER id PK
        TEXT name
        TEXT email
        TEXT phone
        TEXT social_handle "e.g. @mona_ali, optional"
        TEXT preferred_channel "EMAIL, SMS, SOCIAL or WHATSAPP"
    }
    DONATIONS {
        INTEGER id PK
        INTEGER donor_id FK
        INTEGER donation_type_id FK
        TEXT method "CASH, ONLINE, IN_KIND, CHEQUE"
        REAL amount "cash, online, cheque"
        TEXT transaction_ref "online ref or cheque no."
        TEXT item_description "in-kind"
        INTEGER quantity "in-kind"
        REAL estimated_value "in-kind"
        TEXT created_at "ISO timestamp"
        INTEGER urgent "0 or 1"
        TEXT gift_honoree "optional"
        INTEGER anonymous "0 or 1"
    }
    RECEIPTS {
        INTEGER id PK
        INTEGER donation_id FK, UK
        TEXT content
        TEXT created_at
    }
    VOLUNTEERS {
        INTEGER id PK
        TEXT name
        TEXT email
        TEXT phone
        TEXT skills
        TEXT availability
    }
    EVENTS {
        INTEGER id PK
        TEXT name
        INTEGER category_id FK
        TEXT event_date "ISO date"
        TEXT location
        TEXT description
        TEXT status "PLANNED, OPEN, ONGOING, COMPLETED or CANCELLED"
    }
    EVENT_VOLUNTEERS {
        INTEGER event_id PK, FK
        INTEGER volunteer_id PK, FK
    }
    ATTENDEES {
        INTEGER id PK
        INTEGER event_id FK
        TEXT name
        TEXT email
        TEXT phone
        TEXT ticket_number "e.g. TKT-0003-0012"
        INTEGER attended "0 or 1"
    }
    BENEFICIARIES {
        INTEGER id PK
        TEXT name
        TEXT email
        TEXT phone
        TEXT address
        TEXT needs
    }
    PAYMENTS {
        INTEGER id PK
        TEXT donor_name "hidden if anonymous"
        TEXT method "CARD or WALLET"
        TEXT account "last 4 digits only"
        REAL amount
        TEXT status "PAID, DECLINED or REFUNDED"
        TEXT reference
        TEXT reason
        TEXT receipt_number "empty if no donation"
        TEXT created_at
    }
    MESSAGE_LOG {
        INTEGER id PK
        TEXT channel
        TEXT recipient
        TEXT subject
        TEXT body
        TEXT status "SIMULATED or FAILED"
        TEXT sent_at
    }
    USERS {
        INTEGER id PK
        TEXT username UK "COLLATE NOCASE"
        TEXT password_hash "salted PBKDF2"
        TEXT role "ADMIN or STAFF"
        INTEGER active "0 or 1"
    }
    DISTRIBUTIONS {
        INTEGER id PK
        INTEGER beneficiary_id FK
        TEXT item
        INTEGER quantity
        REAL estimated_value
        TEXT distributed_on "ISO date"
        TEXT outcome
    }
    VOLUNTEER_HOURS {
        INTEGER id PK
        INTEGER volunteer_id FK
        INTEGER event_id FK "optional"
        TEXT work_date "ISO date"
        REAL hours
        TEXT notes
    }
```

**Single-table donations.** The four donation kinds share one `donations` table with nullable method-specific columns (a cheque's number is stored in `transaction_ref`). This keeps queries and the "total value" dashboard number simple. `DonationRepository` reads `method` and passes the row to the creator for that method, so the **same creators** build the right subclass when loading from the database.

**What happens on delete.** Deleting a volunteer also deletes their hours and assignments. Deleting an event deletes its attendees and assignments, but logged hours are kept without the event. A beneficiary with distributions can't be deleted.

**No link to `users`.** Other tables don't store who made a change, so `users` stands alone. User changes and refused attempts are written to the activity log.

Foreign keys are switched on (`PRAGMA foreign_keys = ON`) as a safety net under the service-level in-use check. Seed data: donation types *General Fund* (tax), *Zakat* (tax), *Education* (tax), *Food Supplies* (no tax); event categories *Fundraiser*, *Workshop*, *Outreach*.

---

## 7. Key design decisions

| Decision | Alternative considered | Reason |
|---|---|---|
| Only **one** Singleton (`ApplicationLogger`) | Making `Database` a Singleton too | A singleton database would make tests share one DB. Passing `Database` by constructor lets each test use its own temp file. |
| `DonationService` **is** the Subject | A separate `DonationEventPublisher` class | The service is exactly where "a donation was recorded" becomes true; an extra class would only forward calls. |
| Strategies chosen per donor in `DonorNotificationObserver` | Branching on channel inside `CommunicationService` | Branching would undo the Strategy pattern; the context must not know concrete channels. |
| `TaxInformationDecorator` applied conditionally | A `boolean showTax` flag inside `BasicReceipt` | Flags inside the base class are what Decorator replaces; the base receipt never changes. |
| Generic `LookupService<T>` + `LookupRepository<T>` | Copy-pasting code for both lookup tables | Both tables follow the same rules (CR1, CR2); one implementation removes duplication. |
| Simulated payments, and only the last 4 digits are saved | A real payment company | Real payments need a merchant account, and saving card numbers is unsafe. The adapters are where a real company would plug in. |
| Simulated communication | Real SMTP/SMS | Real sending needs accounts and passwords, and tests must not use the network. The simulation is labelled honestly. |
| `Session` is passed through constructors | A Singleton for the logged-in user | Each test gets its own session, for the same reason `Database` isn't a Singleton. |
| Users are deactivated, not deleted | A Delete button on the Users screen | A mistake is easy to undo, and the last active Admin is always protected. |
| Undo history is kept in memory | Saving it in the database | It only has to correct recent mistakes, so it starts empty each time the app opens. |

---

## 8. How Phase 2 fits in

Phase 2 added six patterns without changing the layers. Each one is explained with a diagram in section 5 of [class-diagram.md](class-diagram.md).

| Pattern | Where it sits | What it plugs into |
|---|---|---|
| **Proxy** | `proxy`, between `UserController` and `UserService` | Both sides use the `UserManagement` interface, so neither knows the proxy is there. |
| **Command** | `command`, between `DistributionController` and `DistributionService` | The controller hands every change to `CommandHistory`, which can undo and redo it. |
| **Template Method** | `document`, used by `VolunteerService` and `DonationService` | `TaxStatement` from Phase 1 became a subclass, and its text stayed the same. |
| **State** | `state`, used by `EventService` and `VolunteerService` | The stage is saved in `events.status`. The service builds an `EventLifecycle` from it before each action. |
| **Adapter** | `communication`, as one more `CommunicationStrategy` | `CommunicationService` did not change. It treats WhatsApp like any other channel. |
| **Facade** | `facade`, between `ReportController` and four repositories | The controller makes one call instead of eleven. |

**Access control.** Hiding the Users and Reports buttons from Staff is only for convenience. The real checks are in `UserManagementProxy` and `ReportController`, and they run on every request. Passwords are saved only as salted PBKDF2 hashes.

**Older databases.** `Database.initialize()` creates the missing tables and adds the missing columns, so a Phase 1 database keeps its data. Events saved in Phase 1 become *Open*.

**Not included:** real email, SMS, WhatsApp or social media sending, real money transfers (payments are simulated), and web or mobile versions.
