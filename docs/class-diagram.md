# Ripple — Class Diagram

> The complete UML class diagram of **Ripple**, Phases 1 and 2, plus one focused diagram per design pattern (section 5). It is drawn at **design level**: what each class is for and how the classes connect, not every coding detail (see "What is left out on purpose").

**This diagram is the team contract.** Create classes **with these names and public methods**, and keep the relationships the arrows show. If you need to change a class, update this diagram in the same change. `DiagramConsistencyTest` (`src/test/java/com/ripple/DiagramConsistencyTest.java`) fails the build if the classes in the code and in this diagram drift apart; the only code classes allowed to be missing here are the implementation helpers listed in section 3.

**Printable picture:** [images/class-diagram.svg](images/class-diagram.svg) (zoomable vector) and [images/class-diagram.png](images/class-diagram.png) show the complete diagram below as one UML picture, grouped and coloured by layer and pattern, with the packages in left-to-right columns like the MVC layers. To keep it readable, a dashed "uses" arrow into the shared `ApplicationLogger` and `Result` is drawn only once; section 2 below lists all of them. They are generated from section 2 by [tools/render_class_diagram.py](tools/render_class_diagram.py) (Python 3 + Graphviz, no other dependencies); regenerate them whenever section 2 changes, from the project root:

```bash
python docs/tools/render_class_diagram.py docs/class-diagram.md docs/images/class-diagram.dot
dot -Tsvg docs/images/class-diagram.dot -o docs/images/class-diagram.svg
dot -Tpng -Gdpi=96 docs/images/class-diagram.dot -o docs/images/class-diagram.png
```

Related: [architecture.md](architecture.md) (layers, object wiring, sequence diagrams, database) · [README](../README.md) (how to run, grading items)

---

## 1. How to read this diagram

### Arrows

| Notation (Mermaid) | UML name | Meaning in Ripple | Example |
|---|---|---|---|
| `A --\|> B` (solid line, hollow triangle) | **Generalization** (inheritance) | `A extends B` | `CashDonation --\|> Donation` |
| `A ..\|> B` (dashed line, hollow triangle) | **Realization** | `A implements B` (B is an interface) | `EmailStrategy ..\|> CommunicationStrategy` |
| `A --> B` (solid line, open arrow) | **Association** (the default) | `A` keeps a field of type `B` and calls **5 or fewer** of its methods | `DonationController --> ReceiptRepository` |
| `A o-- B` (hollow diamond at A) | **Aggregation** | `A` keeps a field of type `B`, does not own its life (`B` is created elsewhere and passed in), and calls **more than 5** of its methods; also used where the pattern's own UML in the lab slides has a diamond (Observer's list, Decorator's `wrapped`, Strategy's context) | `LookupService o-- LookupRepository` (7 methods) |
| `A *-- B` (filled diamond at A) | **Composition** | `A` creates and owns `B`; `B` lives and dies with `A` | `MainFrame *-- StatusBar` |
| `A ..> B` (dashed line, open arrow) | **Dependency** | `A` uses `B` only inside a method (parameter, return, local, or `new`) | `CashDonationFactory ..> CashDonation : «create»` |

### Multiplicities

Written at each end of an association: `"1"` exactly one, `"0..1"` optional, `"*"` / `"0..*"` many, `"2"` exactly two.
Example: `Donation "*" --> "1" Donor` — each donation has exactly one donor; a donor can have many donations.

### Member notation

| Symbol | Meaning |
|---|---|
| `+` / `-` / `#` | public / private / protected |
| `name()*` | abstract method |
| `name()$` / `field$` | static method / static field |
| `name() «implements»` | the class **implements** a method that has no body where it is inherited from: an interface method or an abstract method (e.g. `EmailStrategy.send(...)`, `CashDonation.getValue()`, `PlannedState.status()`) |
| `name() «overrides»` | the class **overrides** a method that already has a body in its parent: a concrete method of the superclass or an interface `default` method (e.g. `VolunteerCertificate.footer()`, `UrgentDonation.describe()`, `OpenState.canRegister()`) |
| `name()` with no tag | a method the class adds itself, not inherited from anywhere |
| `List~T~` | generic type, i.e. `List<T>` |
| `<<interface>>`, `<<abstract>>`, `<<enumeration>>`, `<<record>>` | kind of type |
| `<<Singleton>>`, `<<Subject>>`, `<<Observer>>`, `<<Strategy>>`, `<<Context>>`, `<<Component>>`, `<<Decorator>>`, `<<ConcreteCreator>>` | the design-pattern role the class plays |

### What is left out on purpose

- **Plain getters and setters** (`getName()`, `setName(...)`) for the attributes shown — they would double the diagram's size and add nothing. Getters with real logic (e.g. `getReceiptNumber()`) **are** shown, and so is every method a class implements or overrides from an interface or parent class, even a getter (e.g. `Person.getName()` implements `Contactable`), so each subclass shows exactly what it fills in.
- **Constructors**, except where the constructor is part of the pattern (the Singleton's private constructor, the decorator's protected constructor) and for `EventCategory`, whose constructor is its only own member (no empty classes).
- **`Main`**, the composition root that only creates and wires objects. It is a "system" class, so it is described in [architecture.md §4](architecture.md#4-composition-root-object-wiring) instead of drawn (common-mistakes rule 8).
- **Fields that only point to another drawn class** (e.g. a controller's `-eventRepository: EventRepository`). The arrow already shows that relationship, and UML draws it as an attribute *or* an arrow, not both. Fields that hold data (`-amount: double`) or that *are* the pattern (`observers`, `strategy`, `wrapped`, `uniqueInstance`) are shown, and entities keep all their fields.
- **Private helper methods** (e.g. `validateDonor`, `describeChange`), which are coding decisions, not design.
- **View internals:** Swing widget fields (text fields, tables, buttons) and the views' references. Views show their public methods; arrows show the controllers they call.
- **Implementation helpers** `InputValidator`, `ValidationException` and `FormHelper`: small utilities added while coding. They are described in section 3 but not drawn.
- **`toString()` overrides** that only return a display name for combo boxes (`Person`, `DonationMethod`).
- **Swing and JDK classes** (`JPanel`, `JFrame`, `RuntimeException`). Inheritance from them is stated in the class tables below.

### Checked against the course's "Common Mistakes in Class Diagram"

| # | Rule | How this diagram follows it |
|---|---|---|
| 1 | No empty class | Every class shows at least one member, in the complete diagram and in the pattern views (`EventCategory` shows its constructor). |
| 2 | No stand-alone class | Every class has at least one relationship. |
| 3 | No inheritance cycles | All generalizations point one way (e.g. `CashDonation → Donation`, `ThankYouMessageDecorator → ReceiptDecorator`). |
| 4 | Balance the relationship types | Generalization, realization, association, aggregation, composition and dependency are all used, each for its own meaning (table above). |
| 5 | No single inheritance (a parent with one child) | Every superclass has at least two subclasses (`Donation` 5: four kinds + `DonationDecorator`; `DonationFactory` 4, `Person` 4, `DonationDecorator` 3, `LookupEntry` 2, `ReceiptDecorator` 2). The two interfaces with a single implementer, `DonationSubject` and `EventSubject`, are the slides' Subject/WeatherData shape (see section 4). |
| 6 | Use interfaces where possible | `Contactable`, `CommunicationStrategy`, `DonationSubject`, `DonationObserver`, `EventSubject`, `EventObserver`, `Receipt`, `LookupRepository<T>`, `Refreshable`. |
| 7 | Association by default, aggregation if more than 5 functions are used | Counted method by method in the code; the 7 arrows above 5 are aggregations and are listed in section 4. |
| 8 | No "system" class | `Main` (the composition root) is not drawn. |
| 9 | No print statements in core classes | No class in `src/main/java` writes to `System.out` or `System.err`; output goes to the screen, the message log or `ApplicationLogger`. |
| 10 | Real diagrams are large | 87 classes in 11 packages, every one of them in the code, with one smaller view per pattern in section 5. |

---

## 2. Complete diagram

Packages are drawn as namespaces (`com.ripple.<namespace>`).

```mermaid
classDiagram
direction TB

%% ===================== model =====================
namespace model {
    class Contactable {
        <<interface>>
        +getName() String
        +getEmail() String
        +getPhone() String
        +getSocialHandle() String
    }
    class Person {
        <<abstract>>
        -int id
        -String name
        -String email
        -String phone
        +getName() String «implements»
        +getEmail() String «implements»
        +getPhone() String «implements»
    }
    class ContactChannel {
        <<enumeration>>
        EMAIL
        SMS
        SOCIAL
        WHATSAPP
        +getAddressLabel() String
    }
    class DonationMethod {
        <<enumeration>>
        CASH
        ONLINE
        IN_KIND
        CHEQUE
        +getLabel() String
    }
    class Donor {
        -String socialHandle
        -ContactChannel preferredChannel
        +getSocialHandle() String «overrides»
    }
    class Donation {
        <<abstract>>
        -int id
        -Donor donor
        -DonationType donationType
        -LocalDateTime createdAt
        +getMethod()* DonationMethod
        +getValue()* double
        +describe()* String
        +getReceiptNumber() String
        +isTaxDeductible() boolean
        +getBase() Donation
        +getDonorDisplayName() String
        +isUrgent() boolean
        +getHonoree() String
        +isAnonymous() boolean
        +getOptions() List~String~
    }
    class CashDonation {
        -double amount
        +getMethod() DonationMethod «implements»
        +getValue() double «implements»
        +describe() String «implements»
    }
    class OnlineDonation {
        -double amount
        -String transactionReference
        +getMethod() DonationMethod «implements»
        +getValue() double «implements»
        +describe() String «implements»
    }
    class InKindDonation {
        -String itemDescription
        -int quantity
        -double estimatedValue
        +getMethod() DonationMethod «implements»
        +getValue() double «implements»
        +describe() String «implements»
    }
    class ChequeDonation {
        -double amount
        -String chequeNumber
        +getMethod() DonationMethod «implements»
        +getValue() double «implements»
        +describe() String «implements»
    }
    class LookupEntry {
        <<abstract>>
        -int id
        -String name
        -String description
        +toString() String
    }
    class DonationType {
        -boolean taxDeductible
    }
    class EventCategory {
        +EventCategory(int id, String name, String description)
    }
    class Volunteer {
        -String skills
        -String availability
    }
    class EventStatus {
        <<enumeration>>
        PLANNED
        OPEN
        ONGOING
        COMPLETED
        CANCELLED
    }
    class Event {
        -EventStatus status
        -int id
        -String name
        -EventCategory category
        -LocalDate eventDate
        -String location
        -String description
    }
    class Attendee {
        -String ticketNumber
        -boolean attended
        -int eventId
    }
    class Beneficiary {
        -String address
        -String needs
    }
    class Distribution {
        <<record>>
        +int id
        +int beneficiaryId
        +String item
        +int quantity
        +double estimatedValue
        +LocalDate distributedOn
        +String outcome
    }
        class VolunteerHours {
        <<record>>
        +int id
        +int volunteerId
        +Integer eventId
        +LocalDate workDate
        +double hours
        +String notes
    }
    class UserRole {
        <<enumeration>>
        ADMIN
        STAFF
        +getLabel() String
    }
    class User {
        <<record>>
        +int id
        +String username
        +UserRole role
        +boolean active
    }
}

%% ===================== extras =====================
namespace extras {
    class DonationDecorator {
        <<abstract>>
        #Donation wrapped
        #DonationDecorator(Donation wrapped)
        +describe() String «implements»
        +getBase() Donation «overrides»
        +getMethod() DonationMethod «implements»
        +getValue() double «implements»
        +getReceiptNumber() String «overrides»
        +isTaxDeductible() boolean «overrides»
        +getDonorDisplayName() String «overrides»
        +isUrgent() boolean «overrides»
        +getHonoree() String «overrides»
        +isAnonymous() boolean «overrides»
        +getOptions() List~String~ «overrides»
    }
    class UrgentDonation {
        <<Decorator>>
        +isUrgent() boolean «overrides»
        +describe() String «overrides»
        +getOptions() List~String~ «overrides»
    }
    class GiftDonation {
        <<Decorator>>
        -String honoree
        +getHonoree() String «overrides»
        +describe() String «overrides»
        +getOptions() List~String~ «overrides»
    }
    class AnonymousDonation {
        <<Decorator>>
        +String DISPLAY_NAME$
        +getDonorDisplayName() String «overrides»
        +isAnonymous() boolean «overrides»
        +getOptions() List~String~ «overrides»
    }
    class DonationOptions {
        <<record>>
        +boolean urgent
        +String honoree
        +boolean anonymous
        +DonationOptions NONE$
        +isGift() boolean
        +decorate(Donation base) Donation
    }
}

%% ===================== factory =====================
namespace factory {
    class DonationFactory {
        <<abstract>>
        +orderDonation(Donor donor, DonationType type, DonationRequest request) Donation
        #createDonation(Donor donor, DonationType type, DonationRequest request, LocalDateTime createdAt)* Donation
        +getMethod()* DonationMethod
        #requirePositiveAmount(double amount)$ void
    }
    class CashDonationFactory {
        <<ConcreteCreator>>
        #createDonation(Donor donor, DonationType type, DonationRequest request, LocalDateTime createdAt) Donation «implements»
        +getMethod() DonationMethod «implements»
    }
    class OnlineDonationFactory {
        <<ConcreteCreator>>
        #createDonation(Donor donor, DonationType type, DonationRequest request, LocalDateTime createdAt) Donation «implements»
        +getMethod() DonationMethod «implements»
    }
    class InKindDonationFactory {
        <<ConcreteCreator>>
        #createDonation(Donor donor, DonationType type, DonationRequest request, LocalDateTime createdAt) Donation «implements»
        +getMethod() DonationMethod «implements»
    }
    class ChequeDonationFactory {
        <<ConcreteCreator>>
        #createDonation(Donor donor, DonationType type, DonationRequest request, LocalDateTime createdAt) Donation «implements»
        +getMethod() DonationMethod «implements»
    }
    class DonationRequest {
        <<record>>
        +double amount
        +String transactionReference
        +String itemDescription
        +int quantity
        +double estimatedValue
        +LocalDateTime createdAt
    }
}

%% ===================== observer =====================
namespace observer {
    class DonationSubject {
        <<interface>>
        +registerObserver(DonationObserver observer) void
        +removeObserver(DonationObserver observer) void
        +notifyObservers(Donation donation) void
    }
    class DonationObserver {
        <<interface>>
        +update(Donation donation) void
    }
    class DonationLogObserver {
        <<Observer>>
        +update(Donation donation) void «implements»
    }
    class ReceiptObserver {
        <<Observer>>
        +update(Donation donation) void «implements»
        +buildReceipt(Donation donation) Receipt
    }
    class DonorNotificationObserver {
        <<Observer>>
        +update(Donation donation) void «implements»
    }
    class EventSubject {
        <<interface>>
        +registerObserver(EventObserver observer) void
        +removeObserver(EventObserver observer) void
        +notifyObservers(Event event, String change) void
    }
    class EventObserver {
        <<interface>>
        +update(Event event, String change) void
    }
    class AttendeeNotificationObserver {
        <<Observer>>
        +update(Event event, String change) void «implements»
    }
}

%% ===================== receipt =====================
namespace receipt {
    class Receipt {
        <<interface>>
        +render() String
    }
    class BasicReceipt {
        <<Component>>
        -Donation donation
        +render() String «implements»
    }
    class ReceiptDecorator {
        <<abstract>>
        #Receipt wrapped
        #ReceiptDecorator(Receipt wrapped)
        +render() String «implements»
    }
    class ThankYouMessageDecorator {
        <<Decorator>>
        -String donorName
        +render() String «overrides»
    }
    class TaxInformationDecorator {
        <<Decorator>>
        -Donation donation
        +render() String «overrides»
    }
    class TaxStatement {
        <<Concrete Class>>
        -int year
        +getTotalDeductible() double
        #title() String «implements»
        #recipient() String «implements»
        #body() String «implements»
        #summary() String «implements»
    }
}

%% ===================== document =====================
namespace document {
    class OrganizationDocument {
        <<abstract>>
        +render() String
        #title() String
        #recipient() String
        #body() String
        #summary() String
        #footer() String
    }
    class VolunteerCertificate {
        <<Concrete Class>>
        -double totalHours
        -List~String~ eventNames
        -LocalDate issuedOn
        #title() String «implements»
        #recipient() String «implements»
        #body() String «implements»
        #summary() String «implements»
        #footer() String «overrides»
    }
}

%% ===================== communication =====================
namespace communication {
    class CommunicationStrategy {
        <<interface>>
        +getChannel() ContactChannel
        +addressOf(Contactable recipient) String
        +isValidAddress(String address) boolean
        +send(Message message) DeliveryResult
    }
    class EmailStrategy {
        <<Strategy>>
        +getChannel() ContactChannel «implements»
        +addressOf(Contactable recipient) String «implements»
        +isValidAddress(String address) boolean «implements»
        +send(Message message) DeliveryResult «implements»
    }
    class SmsStrategy {
        <<Strategy>>
        +int MAX_LENGTH$
        +getChannel() ContactChannel «implements»
        +addressOf(Contactable recipient) String «implements»
        +isValidAddress(String address) boolean «implements»
        +send(Message message) DeliveryResult «implements»
    }
    class SocialMediaStrategy {
        <<Strategy>>
        +int MAX_LENGTH$
        +getChannel() ContactChannel «implements»
        +addressOf(Contactable recipient) String «implements»
        +isValidAddress(String address) boolean «implements»
        +send(Message message) DeliveryResult «implements»
    }
    class WhatsAppAdapter {
        <<Adapter>>
        +String COUNTRY_CODE$
        -WhatsAppGateway gateway
        +getChannel() ContactChannel «implements»
        +addressOf(Contactable recipient) String «implements»
        +isValidAddress(String address) boolean «implements»
        +send(Message message) DeliveryResult «implements»
        ~toInternational(String phone)$ String
        ~toText(String subject, String body)$ String
    }
    class WhatsAppGateway {
        <<Adaptee>>
        +int OK$
        +int INVALID_NUMBER$
        +int INVALID_TEXT$
        +int MAX_TEXT_LENGTH$
        +pushText(String internationalNumber, String text) int
    }
    class CommunicationService {
        <<Context>>
        -CommunicationStrategy strategy
        +setStrategy(CommunicationStrategy strategy) void
        +getStrategy() CommunicationStrategy
        +send(Contactable recipient, String subject, String body) DeliveryResult
        +sendToAll(List~? extends Contactable~ recipients, String subject, String body) List~DeliveryResult~
    }
    class Message {
        <<record>>
        +String recipientName
        +String address
        +String subject
        +String body
    }
    class DeliveryResult {
        <<record>>
        +boolean success
        +String status
        +String detail
        +simulated(String detail)$ DeliveryResult
        +failed(String detail)$ DeliveryResult
    }
    class MessageLogEntry {
        <<record>>
        +int id
        +ContactChannel channel
        +String recipient
        +String subject
        +String body
        +String status
        +LocalDateTime sentAt
    }
}

%% ===================== payment =====================
namespace payment {
    class PaymentProcessor {
        <<interface>>
        +getMethod() PaymentMethod
        +check(PaymentDetails details) void
        +charge(PaymentDetails details, double amount) PaymentResult
        +refund(String reference) boolean
    }
    class CardPaymentAdapter {
        <<Adapter>>
        -CardGateway gateway
        +getMethod() PaymentMethod «implements»
        +check(PaymentDetails details) void «implements»
        +charge(PaymentDetails details, double amount) PaymentResult «implements»
        +refund(String reference) boolean «implements»
        ~parseExpiry(String text)$ YearMonth
        ~passesLuhn(String digits)$ boolean
    }
    class CardGateway {
        <<Adaptee>>
        +String APPROVED$
        +String NO_FUNDS$
        +String BAD_AMOUNT$
        +String DECLINED_CARD$
        +authorize(String cardNumber, int month, int year, String cvv, long piastres) String
        +reverse(String reference) boolean
    }
    class WalletPaymentAdapter {
        <<Adapter>>
        -WalletGateway gateway
        +getMethod() PaymentMethod «implements»
        +check(PaymentDetails details) void «implements»
        +charge(PaymentDetails details, double amount) PaymentResult «implements»
        +refund(String reference) boolean «implements»
    }
    class WalletGateway {
        <<Adaptee>>
        +long WRONG_CODE$
        +long BAD_AMOUNT$
        +String REFUSED_CODE$
        +transfer(String internationalNumber, String oneTimeCode, BigDecimal pounds) long
        +cancel(long transferNumber) boolean
    }
    class PaymentMethod {
        <<enumeration>>
        CARD
        WALLET
        +getLabel() String
    }
    class PaymentStatus {
        <<enumeration>>
        PAID
        DECLINED
        REFUNDED
    }
    class PaymentDetails {
        <<record>>
        +PaymentMethod method
        +String account
        +String expiry
        +String code
        +maskedAccount() String
    }
    class PaymentResult {
        <<record>>
        +boolean approved
        +String reference
        +String reason
        +approved(String reference)$ PaymentResult
        +declined(String reason)$ PaymentResult
    }
    class Payment {
        <<record>>
        +String donorName
        +String paidWith
        +String maskedAccount
        +double amount
        +PaymentStatus status
        +String reference
        +String reason
        +String receiptNumber
        +LocalDateTime createdAt
    }
}

%% ===================== logging =====================
namespace logging {
    class ApplicationLogger {
        <<Singleton>>
        -ApplicationLogger uniqueInstance$
        -Path logFile
        -Deque~String~ recentEntries
        -ApplicationLogger()
        +getInstance()$ ApplicationLogger
        +info(String message) void
        +error(String message) void
        +getRecentEntries(int limit) List~String~
    }
}

%% ===================== repository =====================
namespace repository {
    class Database {
        +String DEFAULT_PATH$
        -String url
        +fromEnvironment()$ Database
        +getConnection() Connection
        +initialize() void
    }
    class LookupRepository~T~ {
        <<interface>>
        +findAll() List~T~
        +findById(int id) Optional~T~
        +existsByName(String name, int excludeId) boolean
        +insert(T entry) T
        +update(T entry) void
        +delete(int id) void
        +countUsages(int id) int
    }
    class DonationTypeRepository {
        +countUsages(int id) int «implements»
        +findAll() List~DonationType~ «implements»
        +findById(int id) Optional~DonationType~ «implements»
        +existsByName(String name, int excludeId) boolean «implements»
        +insert(DonationType entry) DonationType «implements»
        +update(DonationType entry) void «implements»
        +delete(int id) void «implements»
    }
    class EventCategoryRepository {
        +countUsages(int id) int «implements»
        +findAll() List~EventCategory~ «implements»
        +findById(int id) Optional~EventCategory~ «implements»
        +existsByName(String name, int excludeId) boolean «implements»
        +insert(EventCategory entry) EventCategory «implements»
        +update(EventCategory entry) void «implements»
        +delete(int id) void «implements»
    }
    class DonorRepository {
        +findAll() List~Donor~
        +findById(int id) Optional~Donor~
        +insert(Donor donor) Donor
        +update(Donor donor) void
        +delete(int id) void
        +countDonations(int donorId) int
        +count() int
    }
    class DonationRepository {
        +insert(Donation donation) Donation
        +findAll() List~Donation~
        +count() int
        +totalValue() double
        +countInYear(int year) int
        +totalValueInYear(int year) double
        +totalValueByTypeInYear(int year) Map~String, Double~
    }
    class ReceiptRepository {
        +save(int donationId, String content) void
        +findByDonationId(int donationId) Optional~String~
    }
    class VolunteerRepository {
        +findById(int id) Optional~Volunteer~
        +findAll() List~Volunteer~
        +insert(Volunteer volunteer) Volunteer
        +update(Volunteer volunteer) void
        +delete(int id) void
        +count() int
        +assignToEvent(int volunteerId, int eventId) void
        +findByEvent(int eventId) List~Volunteer~
    }
    class VolunteerHoursRepository {
        +insert(VolunteerHours entry) VolunteerHours
        +findByVolunteer(int volunteerId) List~VolunteerHours~
        +totalHours(int volunteerId) double
        +totalHoursInYear(int year) double
        +findEventNames(int volunteerId) List~String~
    }
    class EventRepository {
        +changeStatus(int id, EventStatus from, EventStatus to) boolean
        +markAttendance(int eventId, int attendeeId, boolean attended) boolean
        +findAll() List~Event~
        +findById(int id) Optional~Event~
        +insert(Event event) Event
        +update(Event event) void
        +delete(int id) void
        +count() int
        +countInYear(int year) int
        +countCompletedInYear(int year) int
        +countRegisteredInYear(int year) int
        +countAttendedInYear(int year) int
        +addAttendee(Attendee attendee) Attendee
        +findAttendees(int eventId) List~Attendee~
    }
    class BeneficiaryRepository {
        +findAll() List~Beneficiary~
        +insert(Beneficiary beneficiary) Beneficiary
        +update(Beneficiary beneficiary) void
        +exists(int id) boolean
        +delete(int id) boolean
        +count() int
    }
    class DistributionRepository {
        +findAll() List~Distribution~
        +insert(Distribution distribution) Distribution
        +delete(int id) Distribution
        +countInYear(int year) int
        +totalValueInYear(int year) double
        +beneficiariesHelpedInYear(int year) int
    }
    class MessageLogRepository {
        +save(ContactChannel channel, Message message, DeliveryResult result) void
        +findAll() List~MessageLogEntry~
    }
    class PaymentRepository {
        +insert(String donorName, PaymentDetails details, double amount, PaymentResult result) int
        +linkReceipt(int id, String receiptNumber) void
        +markRefunded(int id, String reason) void
        +findAll() List~Payment~
    }
    class UserRepository {
        +findAll() List~User~
        +findById(int id) Optional~User~
        +findByUsername(String username) Optional~User~
        +insert(User user, String passwordHash) User
        +update(User user) void
        +findPasswordHash(int userId) Optional~String~
        +updatePasswordHash(int userId, String passwordHash) void
        +count() int
        +countActiveAdmins() int
    }
}

%% ===================== service =====================
namespace service {
    class LookupService~T~ {
        -String entityLabel
        +findAll() List~T~
        +add(T entry) T
        +update(T entry) void
        +delete(int id) void
    }
    class DonationService {
        <<Subject>>
        -List~DonationObserver~ observers
        +registerObserver(DonationObserver observer) void «implements»
        +removeObserver(DonationObserver observer) void «implements»
        +notifyObservers(Donation donation) void «implements»
        +isRegistered(DonationObserver observer) boolean
        +registerDonor(String name, String email, String phone, String socialHandle, ContactChannel channel) Donor
        +updateDonor(int id, String name, String email, String phone, String socialHandle, ContactChannel channel) Donor
        +deleteDonor(int id) Donor
        +findAllDonors() List~Donor~
        +recordDonation(DonationMethod method, int donorId, int donationTypeId, DonationRequest request) Donation
        +recordDonation(DonationMethod method, int donorId, int donationTypeId, DonationRequest request, DonationOptions options) Donation
        +checkDonation(DonationMethod method, int donorId, int donationTypeId, DonationRequest request, DonationOptions options) Donation
        +findAllDonations() List~Donation~
        +buildTaxStatement(int donorId, int year) TaxStatement
    }
    class PaymentService {
        +payForDonation(int donorId, int donationTypeId, double amount, PaymentDetails details, DonationOptions options) Donation
        +findAllPayments() List~Payment~
    }
    class EventService {
        <<Subject>>
        -List~EventObserver~ observers
        +registerObserver(EventObserver observer) void «implements»
        +removeObserver(EventObserver observer) void «implements»
        +notifyObservers(Event event, String change) void «implements»
        +isRegistered(EventObserver observer) boolean
        +changeStage(int id, EventStatus target) void
        +registerAttendee(Attendee attendee) Attendee
        +markAttendance(int eventId, int attendeeId, boolean attended) void
        +deleteEvent(int id) String
        +addEvent(Event event) Event
        +updateEvent(Event event) boolean
    }
    class DistributionService {
        +listDistributions() List~Distribution~
        +record(Distribution distribution) Distribution
        +remove(int id) Distribution
    }
    class VolunteerService {
        +assignToEvent(int volunteerId, int eventId) void
        +logHours(int volunteerId, Integer eventId, double amount, LocalDate date, String notes) VolunteerHours
        +listHours(int volunteerId) List~VolunteerHours~
        +totalHours(int volunteerId) double
        +buildCertificate(int volunteerId) VolunteerCertificate
    }
    class ReminderService {
        +sendReminder(Integer eventId, CommunicationStrategy strategy) List~DeliveryResult~
    }
    class PasswordHasher {
        -int iterations
        +hash(char[] password) String
        +verify(char[] password, String stored) boolean
    }
    class Session {
        -User user
        +logIn(User user) void
        +logOut() void
        +currentUser() Optional~User~
        +isLoggedIn() boolean
        +isAdmin() boolean
        +userChanged(User updated) void
    }
    class AuthenticationService {
        +authenticate(String username, char[] password) User
    }
    class UserManagement {
        <<interface>>
        +listUsers() List~User~
        +addUser(String username, char[] password, UserRole role) User
        +changeRole(int userId, UserRole role) User
        +setActive(int userId, boolean active) User
        +resetPassword(int userId, char[] newPassword) void
    }
    class UserService {
        +createDemoAdminIfNoUsers() boolean
        +listUsers() List~User~ «implements»
        +addUser(String username, char[] password, UserRole role) User «implements»
        +changeRole(int userId, UserRole role) User «implements»
        +setActive(int userId, boolean active) User «implements»
        +resetPassword(int userId, char[] newPassword) void «implements»
    }
}

%% ===================== command =====================
namespace state {
    class EventState {
        <<interface>>
        +status() EventStatus
        +nextStages() Set~EventStatus~
        +canEdit() boolean
        +canRegister() boolean
        +canMarkAttendance() boolean
        +canAssignVolunteers() boolean
    }
    class EventLifecycle {
        -EventState current
        +current() EventState
        +transitionTo(EventStatus target) void
        +requireEdit() void
        +requireRegistration() void
        +requireAttendance() void
        +requireVolunteerAssignment() void
    }
    class PlannedState {
        +status() EventStatus «implements»
        +nextStages() Set~EventStatus~ «overrides»
        +canEdit() boolean «overrides»
        +canAssignVolunteers() boolean «overrides»
    }
    class OpenState {
        +status() EventStatus «implements»
        +nextStages() Set~EventStatus~ «overrides»
        +canEdit() boolean «overrides»
        +canRegister() boolean «overrides»
        +canAssignVolunteers() boolean «overrides»
    }
    class OngoingState {
        +status() EventStatus «implements»
        +nextStages() Set~EventStatus~ «overrides»
        +canMarkAttendance() boolean «overrides»
        +canAssignVolunteers() boolean «overrides»
    }
    class CompletedState {
        +status() EventStatus «implements»
    }
    class CancelledState {
        +status() EventStatus «implements»
    }
}

namespace command {
    class Command {
        <<interface>>
        +execute() void
        +undo() void
        +describe() String
    }
    class CommandHistory {
        -Deque~Command~ undoStack
        -Deque~Command~ redoStack
        +execute(Command command) void
        +undo() Command
        +redo() Command
        +canUndo() boolean
        +canRedo() boolean
    }
    class RecordDistributionCommand {
        -Distribution distribution
        +execute() void «implements»
        +undo() void «implements»
        +describe() String «implements»
    }
    class RemoveDistributionCommand {
        -int id
        -Distribution removed
        +execute() void «implements»
        +undo() void «implements»
        +describe() String «implements»
    }
}

%% ===================== facade =====================
namespace facade {
    class ImpactReportFacade {
        -DonationRepository donations
        -EventRepository events
        -DistributionRepository distributions
        -VolunteerHoursRepository volunteerHours
        +buildReport(int year) ImpactReport
    }
    class ImpactReport {
        <<record>>
        +int year
        +int donationCount
        +double donationTotal
        +Map~String, Double~ donationValueByType
        +int eventCount
        +int completedEventCount
        +int registeredCount
        +int attendedCount
        +int distributionCount
        +double distributionValue
        +int beneficiariesHelped
        +double volunteerHours
        +attendanceRate() double
    }
}

%% ===================== proxy =====================
namespace proxy {
    class UserManagementProxy {
        <<Proxy>>
        -UserManagement realUsers
        -Session session
        -requireAdmin(String action) void
        +listUsers() List~User~ «implements»
        +addUser(String username, char[] password, UserRole role) User «implements»
        +changeRole(int userId, UserRole role) User «implements»
        +setActive(int userId, boolean active) User «implements»
        +resetPassword(int userId, char[] newPassword) void «implements»
    }
}

%% ===================== controller =====================
namespace controller {
    class Result {
        <<record>>
        +boolean success
        +String message
        +ok(String message)$ Result
        +fail(String message)$ Result
    }
    class DashboardSummary {
        <<record>>
        +int donors
        +int donations
        +double totalDonationValue
        +int volunteers
        +int events
        +int beneficiaries
        +List~String~ recentActivity
    }
    class LookupKind {
        <<enumeration>>
        DONATION_TYPE
        EVENT_CATEGORY
        +getTitle() String
        +hasTaxFlag() boolean
    }
    class Audience {
        <<enumeration>>
        DONORS
        VOLUNTEERS
        BENEFICIARIES
        EVENT_ATTENDEES
        +getLabel() String
    }
    class LookupController {
        +list(LookupKind kind) List~LookupEntry~
        +listDonationTypes() List~DonationType~
        +listEventCategories() List~EventCategory~
        +save(LookupKind kind, Integer id, String name, String description, boolean taxDeductible) Result
        +delete(LookupKind kind, int id) Result
    }
    class DonationController {
        +listDonors() List~Donor~
        +saveDonor(Integer id, String name, String email, String phone, String socialHandle, String channel) Result
        +deleteDonor(int id) Result
        +recordDonation(int donorId, int typeId, String method, String amount, String transactionRef, String item, String quantity, String estimatedValue) Result
        +recordDonation(int donorId, int typeId, String method, String amount, String transactionRef, String item, String quantity, String estimatedValue, boolean urgent, String honoree, boolean anonymous) Result
        +listDonations() List~Donation~
        +getReceipt(int donationId) String
        +getTaxStatement(int donorId, String year) Result
        +setDonorNotifications(boolean enabled) void
        +isDonorNotificationsEnabled() boolean
    }
    class PaymentController {
        +payOnline(int donorId, int typeId, String amount, PaymentMethod method, String account, String expiry, String code, boolean urgent, String honoree, boolean anonymous) Result
        +listPayments() List~Payment~
    }
    class VolunteerController {
        +listVolunteers() List~Volunteer~
        +saveVolunteer(Integer id, String name, String email, String phone, String skills, String availability) Result
        +deleteVolunteer(int id) Result
        +assignToEvent(int volunteerId, int eventId) 
        +listHours(int volunteerId) List~VolunteerHours~
        +totalHours(int volunteerId) double
        +logHours(int volunteerId, int eventId, String hours, String date, String notes) Result
        +getCertificate(int volunteerId) Result
    }
    class EventController {
        +changeStage(int id, EventStatus target) Result
        +permissions(Event event) EventState
        +markAttendance(int eventId, int attendeeId, boolean attended) Result
        +listEvents() List~Event~
        +saveEvent(Integer id, String name, int categoryId, String date, String location, String description) Result
        +deleteEvent(int id) Result
        +registerAttendee(int eventId, String name, String email, String phone) Result
        +listAttendees(int eventId) List~Attendee~
        +listVolunteers(int eventId) List~Volunteer~
    }
    class BeneficiaryController {
        +listBeneficiaries() List~Beneficiary~
        +saveBeneficiary(Integer id, String name, String email, String phone, String address, String needs) Result
        +deleteBeneficiary(int id) Result
    }
    class DistributionController {
        +listDistributions() List~Distribution~
        +recordDistribution(int beneficiaryId, String item, String quantity, String value, String date, String outcome) Result
        +removeDistribution(int id) Result
        +undo() Result
        +redo() Result
        +canUndo() boolean
        +canRedo() boolean
    }
    class CommunicationController {
        +sendToGroup(Audience audience, Integer eventId, String channel, String subject, String body) Result
        +sendReminder(Integer eventId, String channel) Result
        +listMessageLog() List~MessageLogEntry~
        +getMessageLimit(ContactChannel channel) int
    }
    class DashboardController {
        +getSummary() DashboardSummary
    }
    class ReportController {
        +int RECENT_ACTIVITY_LIMIT$
        +int FIRST_YEAR$
        +int LAST_YEAR$
        +buildReport(String year) ReportOutcome
        +recentActivity() List~String~
    }
    class ReportOutcome {
        <<record>>
        +Result result
        +ImpactReport report
        +fail(String message)$ ReportOutcome
    }
    class LoginController {
        +logIn(String username, char[] password) Result
    }
    class UserController {
        +listUsers() List~User~
        +addUser(String username, char[] password, UserRole role) Result
        +changeRole(int userId, UserRole role) Result
        +setActive(int userId, boolean active) Result
        +resetPassword(int userId, char[] newPassword) Result
    }
}

%% ===================== view =====================
namespace view {
    class Refreshable {
        <<interface>>
        +refresh() void
    }
    class StatusBar {
        +showResult(Result result) void
    }
    class LoginDialog {
        +showAndWait() Result
    }
    class MainFrame {
        +addScreen(String name, JPanel screen) void
        +getStatusBar() StatusBar
    }
    class DashboardPanel {
        +refresh() void «implements»
    }
    class DonationsPanel {
        +refresh() void «implements»
    }
    class PaymentsPanel {
        +refresh() void «implements»
    }
    class VolunteersPanel {
        +refresh() void «implements»
    }
    class EventsPanel {
        +refresh() void «implements»
    }
    class BeneficiariesPanel {
        +refresh() void «implements»
    }
    class DistributionsPanel {
        +refresh() void «implements»
    }
    class CommunicationPanel {
        +refresh() void «implements»
    }
    class ReportsPanel {
        +refresh() void «implements»
    }
    class UsersPanel {
        +refresh() void «implements»
    }
    class LookupPanel {
        +refresh() void «implements»
    }
    class LookupTablePanel {
        +refresh() void «implements»
    }
}

%% ---------- model relationships ----------
Person ..|> Contactable
Donor --|> Person
Volunteer --|> Person
Attendee --|> Person
Beneficiary --|> Person
Donor "*" --> "1" ContactChannel : preferredChannel
CashDonation --|> Donation
OnlineDonation --|> Donation
InKindDonation --|> Donation
ChequeDonation --|> Donation
Donation "*" --> "1" Donor : donor
Donation "*" --> "1" DonationType : donationType
Donation ..> DonationMethod
DonationType --|> LookupEntry
EventCategory --|> LookupEntry
Event "*" --> "1" EventCategory : category
Attendee "*" --> "1" Event : eventId
Event "*" -- "*" Volunteer : assigned via event_volunteers
User "*" --> "1" UserRole : role

%% ---------- Factory Method ----------
CashDonationFactory --|> DonationFactory
OnlineDonationFactory --|> DonationFactory
InKindDonationFactory --|> DonationFactory
ChequeDonationFactory --|> DonationFactory
DonationFactory ..> Donation : «create» (factory method)
DonationFactory ..> DonationRequest : reads
CashDonationFactory ..> CashDonation : «create»
OnlineDonationFactory ..> OnlineDonation : «create»
InKindDonationFactory ..> InKindDonation : «create»
ChequeDonationFactory ..> ChequeDonation : «create»

%% ---------- Observer ----------
DonationService ..|> DonationSubject
DonationLogObserver ..|> DonationObserver
ReceiptObserver ..|> DonationObserver
DonorNotificationObserver ..|> DonationObserver
DonationService "1" o-- "0..*" DonationObserver : observers
DonationLogObserver --> "1" ApplicationLogger
ReceiptObserver --> "1" ReceiptRepository
DonorNotificationObserver --> "1" CommunicationService
DonorNotificationObserver --> "4" CommunicationStrategy : strategies
PlannedState ..|> EventState
OpenState ..|> EventState
OngoingState ..|> EventState
CompletedState ..|> EventState
CancelledState ..|> EventState
EventLifecycle --> "1" EventState : current
EventService ..> EventLifecycle : checks actions
VolunteerService ..> EventLifecycle : checks stage
EventController ..> EventLifecycle : reads permissions
Event --> EventStatus : persisted stage
EventService ..|> EventSubject
EventService "1" o-- "0..*" EventObserver : observers
AttendeeNotificationObserver ..|> EventObserver
AttendeeNotificationObserver --> "1" EventRepository
AttendeeNotificationObserver --> "1" CommunicationService
AttendeeNotificationObserver --> "*" CommunicationStrategy : strategies
EventService --> "1" EventRepository
EventService ..> ApplicationLogger : failing observer

%% ---------- Decorator ----------
BasicReceipt ..|> Receipt
ReceiptDecorator ..|> Receipt
ReceiptDecorator o-- "1" Receipt : wrapped
ThankYouMessageDecorator --|> ReceiptDecorator
TaxInformationDecorator --|> ReceiptDecorator
BasicReceipt o-- "1" Donation : 7 methods
TaxInformationDecorator --> "1" Donation
ReceiptObserver ..> BasicReceipt : «create»
ReceiptObserver ..> ThankYouMessageDecorator : «create»
ReceiptObserver ..> TaxInformationDecorator : «create»
TaxStatement --> "1" Donor
TaxStatement --> "*" Donation : donations
DonationService ..> TaxStatement : «create»
DonationController ..> TaxStatement
DonationDecorator --|> Donation
DonationDecorator o-- "1" Donation : wrapped
UrgentDonation --|> DonationDecorator
GiftDonation --|> DonationDecorator
AnonymousDonation --|> DonationDecorator
DonationOptions ..> UrgentDonation : «create»
DonationOptions ..> GiftDonation : «create»
DonationOptions ..> AnonymousDonation : «create»
DonationService ..> DonationOptions : decorate()
DonationRepository ..> DonationOptions : decorate() on load
DonationController ..> DonationOptions : «create»

%% ---------- Strategy ----------
EmailStrategy ..|> CommunicationStrategy
SmsStrategy ..|> CommunicationStrategy
SocialMediaStrategy ..|> CommunicationStrategy
CommunicationService o-- "0..1" CommunicationStrategy : strategy
CommunicationService --> "1" MessageLogRepository

%% ---------- Adapter ----------
WhatsAppAdapter ..|> CommunicationStrategy
WhatsAppAdapter --> "1" WhatsAppGateway : adaptee
CardPaymentAdapter ..|> PaymentProcessor
WalletPaymentAdapter ..|> PaymentProcessor
CardPaymentAdapter --> "1" CardGateway : adaptee
WalletPaymentAdapter --> "1" WalletGateway : adaptee
PaymentProcessor ..> PaymentDetails
PaymentProcessor ..> PaymentResult
PaymentDetails --> "1" PaymentMethod
Payment --> "1" PaymentStatus
PaymentService --> "2" PaymentProcessor : processors
PaymentService --> "1" PaymentRepository
PaymentService --> "1" DonationService : checkDonation / recordDonation / findAllDonations
PaymentService ..> DonationRequest : «create»
PaymentService ..> ApplicationLogger : logs payments
PaymentRepository --> Database
PaymentRepository ..> Payment : «create»
PaymentService ..> Payment : «create»
PaymentController --> "1" PaymentService
PaymentController ..> PaymentDetails : «create»
PaymentController ..> DonationOptions : «create»
PaymentController ..> ApplicationLogger : logs errors
PaymentController ..> Result
ReminderService --> "1" EventRepository
ReminderService --> "1" CommunicationService : own instance
ReminderService ..> EventStatus : refuses ended events
CommunicationService ..> Message
CommunicationService ..> DeliveryResult
CommunicationStrategy ..> Contactable
CommunicationStrategy ..> ContactChannel

%% ---------- Proxy ----------
UserManagementProxy ..|> UserManagement
UserManagementProxy --> "1" UserService : realUsers
UserManagementProxy --> "1" Session : checks isAdmin()
UserManagementProxy ..> ApplicationLogger : logs refusals

%% ---------- repositories ----------
DonationTypeRepository ..|> LookupRepository
EventCategoryRepository ..|> LookupRepository
DonationTypeRepository --> Database
EventCategoryRepository --> Database
DonorRepository --> Database
DonationRepository --> Database
DonationRepository --> "4" DonationFactory : rebuilds rows
ReceiptRepository --> Database
VolunteerRepository --> Database
EventRepository --> Database
BeneficiaryRepository --> Database
MessageLogRepository --> Database
MessageLogRepository ..> MessageLogEntry
UserRepository --> Database
UserRepository ..> User

%% ---------- services ----------
LookupService o-- "1" LookupRepository
DonationService --> "4" DonationFactory : factories
DonationService o-- "1" DonorRepository
DonationService --> "1" DonationRepository
DonationService --> "1" LookupRepository : donation types
DonationService ..> ApplicationLogger : failing observer
AuthenticationService --> "1" UserRepository
AuthenticationService --> "1" PasswordHasher
Session --> "0..1" User : logged in
UserService ..|> UserManagement
UserService --> "1" UserRepository
UserService --> "1" PasswordHasher
UserService ..> ApplicationLogger : logs changes

%% ---------- controllers ----------
LookupController --> "2" LookupService
LookupController ..> LookupKind
LookupController ..> ApplicationLogger : logs changes
DonationController o-- "1" DonationService
DonationController --> "1" ReceiptRepository
DonationController --> "1" DonorNotificationObserver : registerObserver / removeObserver
VolunteerController o-- "1" VolunteerRepository
EventController --> "1" EventService
EventController --> "1" EventRepository
EventController --> "1" VolunteerRepository
BeneficiaryController --> "1" BeneficiaryRepository
CommunicationController --> "1" CommunicationService
CommunicationController --> "4" CommunicationStrategy : strategies
CommunicationController --> "1" ReminderService
CommunicationController --> "1" MessageLogRepository
CommunicationController ..> Audience
CommunicationController ..> SmsStrategy : reads MAX_LENGTH
CommunicationController ..> SocialMediaStrategy : reads MAX_LENGTH
DonationController ..> ApplicationLogger : logs changes
VolunteerController ..> ApplicationLogger : logs changes
EventController ..> ApplicationLogger : logs changes
BeneficiaryController ..> ApplicationLogger : logs changes
CommunicationController ..> ApplicationLogger : logs sends
DashboardController --> "1" ApplicationLogger
DashboardController ..> DashboardSummary : «create»
LookupController ..> Result
DonationController ..> Result
VolunteerController ..> Result
EventController ..> Result
BeneficiaryController ..> Result
CommunicationController ..> Result
LoginController --> "1" AuthenticationService
LoginController --> "1" Session
LoginController ..> Result
LoginController ..> ApplicationLogger : logs logins
UserController --> "1" UserManagement
UserController --> "1" Session
UserController ..> Result
UserController ..> ApplicationLogger : logs errors

%% ---------- views ----------
LoginDialog --> "1" LoginController
LoginDialog *-- "1" StatusBar
MainFrame *-- "1" StatusBar
MainFrame --> "1" DashboardPanel
MainFrame --> "1" DonationsPanel
MainFrame --> "1" VolunteersPanel
MainFrame --> "1" EventsPanel
MainFrame --> "1" BeneficiariesPanel
MainFrame --> "1" CommunicationPanel
MainFrame --> "1" ReportsPanel
MainFrame --> "0..1" UsersPanel : Admin only
MainFrame --> "1" LookupPanel
LookupPanel *-- "2" LookupTablePanel
DashboardPanel ..|> Refreshable
DonationsPanel ..|> Refreshable
VolunteersPanel ..|> Refreshable
EventsPanel ..|> Refreshable
BeneficiariesPanel ..|> Refreshable
CommunicationPanel ..|> Refreshable
ReportsPanel ..|> Refreshable
UsersPanel ..|> Refreshable
LookupPanel ..|> Refreshable
LookupTablePanel ..|> Refreshable
DashboardPanel --> DashboardController
DonationsPanel o-- DonationController
DonationsPanel --> LookupController
DonationsPanel --> PaymentController
DonationsPanel *-- PaymentsPanel
PaymentsPanel ..|> Refreshable
PaymentsPanel --> PaymentController
PaymentsPanel ..> Payment
VolunteersPanel --> VolunteerController
VolunteersPanel --> EventController
EventsPanel o-- EventController
EventsPanel --> LookupController
BeneficiariesPanel --> BeneficiaryController
BeneficiariesPanel *-- DistributionsPanel
DistributionsPanel ..|> Refreshable
DistributionsPanel --> BeneficiaryController
DistributionsPanel --> DistributionController
DistributionController --> DistributionService
DistributionController --> CommandHistory
DistributionController ..> RecordDistributionCommand : creates
DistributionController ..> RemoveDistributionCommand : creates
CommandHistory --> "0..*" Command
RecordDistributionCommand ..|> Command
RemoveDistributionCommand ..|> Command
RecordDistributionCommand --> DistributionService
RemoveDistributionCommand --> DistributionService
DistributionService --> DistributionRepository
DistributionService --> BeneficiaryRepository
DistributionRepository --> Database
DistributionRepository ..> Distribution
Beneficiary "1" -- "0..*" Distribution : receives
TaxStatement --|> OrganizationDocument
VolunteerCertificate --|> OrganizationDocument
VolunteerCertificate --> "1" Volunteer
VolunteerController --> VolunteerService
VolunteerController ..> VolunteerCertificate
VolunteerController ..> VolunteerHours
VolunteerService --> VolunteerRepository
VolunteerService --> VolunteerHoursRepository
VolunteerService --> EventRepository
VolunteerService ..> VolunteerCertificate : «create»
VolunteerHoursRepository --> Database
VolunteerHoursRepository ..> VolunteerHours
Volunteer "1" -- "0..*" VolunteerHours : works
CommunicationPanel --> CommunicationController
CommunicationPanel --> EventController
ReportsPanel --> ReportController
UsersPanel --> UserController
ReportController --> "1" ImpactReportFacade
ReportController ..> ReportOutcome : «create»
ReportController ..> ApplicationLogger : logs reports
ReportOutcome --> "1" Result
ReportOutcome --> "0..1" ImpactReport
ImpactReportFacade --> DonationRepository
ImpactReportFacade --> EventRepository
ImpactReportFacade --> DistributionRepository
ImpactReportFacade --> VolunteerHoursRepository
ImpactReportFacade ..> ImpactReport : «create»
LookupTablePanel --> LookupController
StatusBar ..> Result

```

> `Main` is not drawn (see "What is left out on purpose"). `DashboardController` also holds the five counting repositories (`DonorRepository`, `DonationRepository`, `VolunteerRepository`, `EventRepository`, `BeneficiaryRepository`), and `CommunicationController` holds the four repositories it reads recipients from. Those arrows are listed as fields in the classes rather than drawn, to keep the picture readable.

---

## 3. Classes by package

### `com.ripple.model` — domain entities (Model)
| Class | Kind | Responsibility |
|---|---|---|
| `Contactable` | interface | Anything Ripple can message: name, email, phone. Lets communication treat donors, volunteers, attendees and beneficiaries the same way (polymorphism). |
| `Person` | abstract class | The fields every person shares (id, name, email, phone) and their getters; implements `Contactable`. `Donor`, `Volunteer`, `Attendee` and `Beneficiary` extend it instead of repeating them. |
| `EventStatus` | enum | Stage stored with each event. |
| `ContactChannel` | enum | `EMAIL`, `SMS`, `SOCIAL`, `WHATSAPP`. |
| `DonationMethod` | enum | `CASH`, `ONLINE`, `IN_KIND`, `CHEQUE` — the key of the creators map built in `Main`. |
| `Donor` | class | `extends Person`. A person or company that donates; has a preferred channel (CR5). |
| `Donation` | abstract class | Common donation data (donor, type, timestamp — CR3) and the abstract operations each kind must define. |
| `CashDonation`, `OnlineDonation`, `InKindDonation`, `ChequeDonation` | classes | The four concrete donation kinds (Concrete Products); each computes its own `getValue()` and `describe()`. |
| `LookupEntry` | abstract class | Shared shape of lookup rows: id, name, description. |
| `DonationType` | class | Lookup row, plus the tax-deductible flag (CR4). |
| `EventCategory` | class | Lookup row. |
| `Volunteer`, `Attendee`, `Beneficiary` | classes | `extend Person`. The people of the other modules, each adding only its own fields. |
| `Distribution` | record | A beneficiary's item, quantity, estimated value, date and outcome. |
| `Event` | class | An event of the Events module. |
| `VolunteerHours` | record | One entry of volunteer work: volunteer, optional event, date, hours and notes. |
| `User` | record | Someone who can log in: username, role and whether they are active. Has no password hash, so a screen or a log line can't show it. |
| `UserRole` | enum | `ADMIN`, `STAFF`. |

### `com.ripple.factory` — Factory Method pattern
| Class | Kind | Responsibility |
|---|---|---|
| `DonationFactory` | abstract class | **Creator.** `orderDonation(...)` is the fixed workflow (shared checks, time stamp) and calls the abstract factory method `createDonation(...)`. |
| `CashDonationFactory`, `OnlineDonationFactory`, `InKindDonationFactory`, `ChequeDonationFactory` | classes | **Concrete Creators.** Each implements `createDonation(...)` for its own `Donation` subclass and validates that kind's fields; `getMethod()` is its key in the creators map. |
| `DonationRequest` | record | Carries the already-parsed form values into the creator (a cheque's number travels in `transactionReference`). |

### `com.ripple.observer` — Observer pattern
| Class | Kind | Responsibility |
|---|---|---|
| `DonationSubject` | interface | registerObserver / removeObserver / notifyObservers. |
| `DonationObserver` | interface | `update(donation)` (push model: the donation is passed in). |
| `DonationLogObserver` | class | Writes the donation to the application log. |
| `ReceiptObserver` | class | Builds the decorated receipt and stores it. |
| `DonorNotificationObserver` | class | Picks the strategy for the donor's preferred channel and sends a thank-you. |
| `EventSubject` | interface | registerObserver / removeObserver / notifyObservers, for events. |
| `EventObserver` | interface | `update(event, change)` (push model: the event and the change in words are passed in). |
| `AttendeeNotificationObserver` | class | Messages every attendee of a changed event: by Email, or by SMS if they have no valid email. |

### `com.ripple.receipt` — Decorator pattern
| Class | Kind | Responsibility |
|---|---|---|
| `Receipt` | interface | Component: `render()` returns the receipt text. |
| `BasicReceipt` | class | Concrete component: receipt number, date, donor, type, method, value. |
| `ReceiptDecorator` | abstract class | Holds a wrapped `Receipt` and delegates to it. |
| `ThankYouMessageDecorator` | class | Appends a personal thank-you. |
| `TaxInformationDecorator` | class | Appends the tax-deductible statement and amount. |
| `TaxStatement` | class | Not part of the Decorator pattern. It is a Template Method concrete class (extends OrganizationDocument): a donor's yearly tax document, Built by `DonationService.buildTaxStatement(...)`. |

### `com.ripple.extras` — Decorator pattern (donation extras)
| Class | Kind | Responsibility |
|---|---|---|
| `DonationDecorator` | abstract class | **Decorator** for donations: `extends Donation` and wraps one, forwarding every method to it. |
| `UrgentDonation`, `GiftDonation`, `AnonymousDonation` | classes | **Concrete decorators.** Urgent: listed first, description starts with "URGENT: ". Gift: adds "(gift in honor of …)". Anonymous: shows "Anonymous donor" in lists, the log and the Dashboard, while the real donor still gets the receipt and thank-you. |
| `DonationOptions` | record | The extras the donor ticked; `decorate(...)` is the one place that wraps a donation, used both when it is recorded and when it is loaded. |

### `com.ripple.communication` — Strategy pattern
| Class | Kind | Responsibility |
|---|---|---|
| `CommunicationStrategy` | interface | One way of sending a message: which address to use, how to validate it, how to send. |
| `EmailStrategy`, `SmsStrategy`, `SocialMediaStrategy` | classes | Simulated email / SMS / social media message (status `SIMULATED`; the message log is the visible output). Social media uses the donor's handle (only donors have one) and allows 280 characters. |
| `WhatsAppAdapter` | class | **Adapter** (Phase 2): a `CommunicationStrategy` that sends through `WhatsAppGateway`. Turns local numbers into international ones, joins subject and body, and turns the gateway's code into a `DeliveryResult`. |
| `WhatsAppGateway` | class | **Adaptee** (Phase 2): a simulated outside WhatsApp service with its own interface (`pushText(number, text)` returns a number code). Knows nothing about Ripple. |
| `CommunicationService` | class | Context: holds the current strategy, validates, sends, writes the message log. |
| `Message`, `DeliveryResult`, `MessageLogEntry` | records | Data passed in and out. |

### `com.ripple.payment` — payment module (Adapter pattern)
| Class | Kind | Responsibility |
|---|---|---|
| `PaymentProcessor` | interface | **Target**: checks the details, charges and refunds. |
| `CardPaymentAdapter`, `WalletPaymentAdapter` | classes | **Adapters**: check the typed details and translate the call and the answer for one company. |
| `CardGateway`, `WalletGateway` | classes | **Adaptees**: simulated outside companies, each with its own interface. No real money is taken. |
| `PaymentDetails` | record | What the donor typed. Never saved or logged; only `maskedAccount()` is kept. |
| `PaymentResult`, `Payment` | records | The answer to a charge, and one row of the payment history. |
| `PaymentMethod`, `PaymentStatus` | enums | `CARD`, `WALLET` and `PAID`, `DECLINED`, `REFUNDED`. |

### `com.ripple.logging` — Singleton pattern
| Class | Kind | Responsibility |
|---|---|---|
| `ApplicationLogger` | class | The one shared log: appends to `logs/ripple.log` and keeps recent entries for the Dashboard. |

### `com.ripple.repository` — persistence (Model)
| Class | Responsibility |
|---|---|
| `Database` | Connection URL (from `RIPPLE_DB_PATH`), opens connections with foreign keys on, creates schema and seed data. |
| `LookupRepository<T>` | Common contract for both lookup tables, including `countUsages` for CR2. |
| `DonationTypeRepository`, `EventCategoryRepository` | SQL for the two lookup tables. |
| `DonorRepository`, `DonationRepository`, `ReceiptRepository`, `VolunteerRepository`, `EventRepository`, `BeneficiaryRepository`, `MessageLogRepository` | SQL for each table group. `DonationRepository` uses the creator for each row's method to rebuild the right subclass. |
| `PaymentRepository` | Saves payment attempts with a masked account, links them to a receipt number and marks refunds. |
| `DistributionRepository` | Reads, inserts and deletes distribution rows. Can restore the original row id. |
| `VolunteerHoursRepository` | Saves a volunteer's hours, lists them, adds them up and finds the events they worked at. |
| `UserRepository` | Saves, finds and updates users, and counts the active Admins. Password hashes have their own methods. |
| Year figures for the report | `DonationRepository`, `EventRepository`, `DistributionRepository` and `VolunteerHoursRepository` each have `...InYear(year)` methods that count or add up one calendar year. `ImpactReportFacade` is their only caller. |

### `com.ripple.service` — business rules (Model)
| Class | Responsibility |
|---|---|
| `LookupService<T>` | One implementation of the lookup rules (CR1, CR2) used for both tables. |
| `DonationService` | Registers donors, records donations through the creator for the chosen method, builds yearly tax statements, and is the Observer **Subject** for donations. |
| `PaymentService` | Charges the donor, then records the online donation. Refunds the payment if the donation can't be saved. Also lists all money received, including cash and cheques. |
| `EventService` | Saves events and is the Observer **Subject** for events: notifies its observers when an event's date or location changes. |
| `DistributionService` | The Command receiver. Checks distribution rules and saves or removes rows. |
| `ReminderService` | Reminds all attendees of an event on one channel. Refuses missing, past, Completed and Cancelled events, and events with no attendees. Has its own `CommunicationService`, so it never changes the channel chosen on the screen. |
| `VolunteerService` | Assigns volunteers to events that aren't Completed or Cancelled, checks the hours rules (above 0, at most 24, not in the future, volunteer and event exist) and builds a volunteer's certificate. |
| `PasswordHasher` | Turns a password into a salted PBKDF2 hash and checks a typed password against a saved hash. |
| `Session` | Holds the logged-in user and says whether they are an Admin. Passed through constructors, not a Singleton. |
| `AuthenticationService` | Checks a username and password. Gives the same message for an unknown user and a wrong password, and refuses deactivated users. |
| `UserManagement` | interface, the Proxy's **Subject**: list and add users, change a role, activate or deactivate, reset a password. |
| `UserService` | The Proxy's **Real Subject**. Checks the user rules (unique username, password length, the last active Admin stays) and creates the demo Admin on first run. |

### `com.ripple.document` — Template Method pattern
| Class | Kind | Responsibility |
|---|---|---|
| `OrganizationDocument` | abstract class | The template: `final render()` runs `title()`, `recipient()`, `body()`, `summary()` and then the `footer()` hook, always in that order. |
| `VolunteerCertificate` | class | Concrete class: a volunteer's name, total hours and events. Overrides the `footer()` hook with a signature line. |

(`TaxStatement`, in `receipt`, is the other concrete class.)
### `com.ripple.state` — State pattern

| Class | Role |
|---|---|
| `EventLifecycle` | Context that delegates permissions and validates transitions. |
| `EventState` | Interface for allowed actions and destinations. |
| `PlannedState` | Allows edits, opening and cancellation. |
| `OpenState` | Allows edits, ticket registration, starting and cancellation. |
| `OngoingState` | Allows attendance changes and completion. |
| `CompletedState`, `CancelledState` | Terminal states with read-only records. |

### `com.ripple.command` — Command pattern
| Class | Responsibility |
|---|---|
| `Command` | Defines how to execute, undo and describe an action. |
| `RecordDistributionCommand` | Saves a distribution and remembers the saved row so it can remove it on undo. |
| `RemoveDistributionCommand` | Removes a distribution and remembers the deleted row so it can restore it on undo. |
| `CommandHistory` | Invokes commands and manages the undo and redo stacks. |

### `com.ripple.facade` — Facade pattern
| Class | Responsibility |
|---|---|
| `ImpactReportFacade` | The Facade. `buildReport(year)` asks the donation, event, distribution and volunteer-hours repositories for their figures and combines them. Collects only; the rules stay in the services. |
| `ImpactReport` | The result: one year's counts, values, donation value per type, completed events, beneficiaries helped and volunteer hours. `attendanceRate()` is the percent of registered people who attended the completed events, or 0 when nobody registered. |

### `com.ripple.proxy` — Proxy pattern
| Class | Responsibility |
|---|---|
| `UserManagementProxy` | The protection Proxy. Has the same interface as `UserService`, checks on every call that an Admin is logged in, then passes the call on or refuses and logs it. |

### `com.ripple.controller` — Controllers
| Class | Responsibility |
|---|---|
| `LookupController`, `DonationController`, `VolunteerController`, `EventController`, `BeneficiaryController`, `CommunicationController`, `DashboardController` | One per screen. Parse UI strings, call services/repositories, turn exceptions into `Result`. |
| `PaymentController` | Pays for an online donation and lists the payments. |
| `DistributionController` | Parses the distribution form and sends commands to the history. |
| `ReportController` | The Facade's client. Checks that the user is an Admin and that the year is valid, makes one call to `ImpactReportFacade`, and turns the outcome into a `Result`. |
| `ReportOutcome` | A `Result` plus the `ImpactReport` (none when the request failed). |
| `LoginController` | Checks a login through `AuthenticationService` and saves the user in the `Session`. |
| `UserController` | The Proxy's client. Turns the Users screen's actions into `Result`s, and updates the `Session` when Admins change themselves. |
| `Result` | Success flag + message for the status bar (CR6). |
| `DashboardSummary` | Numbers and recent activity for the Dashboard. |
| `LookupKind`, `Audience` | Which lookup table / which recipient group the user picked. |

### `com.ripple.view` — Views (Swing)
| Class | Responsibility |
|---|---|
| `LoginDialog` | `extends JDialog`. The login window, shown before `MainFrame`. Closing it closes the app. |
| `MainFrame` | `extends JFrame`. The **User Control Panel**: sidebar, `CardLayout` content area, status bar. Staff don't get the Users and Reports buttons. |
| `DashboardPanel`, `DonationsPanel`, `VolunteersPanel`, `EventsPanel`, `BeneficiariesPanel`, `CommunicationPanel`, `LookupPanel` | `extends JPanel`. One screen each. |
| `PaymentsPanel` | The *Payments* tab inside the Donations screen: card, wallet, cash and cheque payments, and declined ones. |
| `DistributionsPanel` | Displays distribution records, the form and the four command buttons inside the Beneficiaries screen. |
| `ReportsPanel` | `extends JPanel`. The Reports screen: year chooser, *Build report* button, the figures, donation value by type and recent activity. |
| `UsersPanel` | `extends JPanel`. The Users screen, for Admins only: the user list, a form to add a user, and buttons to change the selected one. |
| `LookupTablePanel` | `extends JPanel`. Reusable list/add/edit/delete table, used once per `LookupKind`. |
| `StatusBar` | `extends JLabel`. Shows a `Result` in green or red. |
| `Refreshable` | Implemented by every screen so `MainFrame` can reload data when a screen is shown. |

### `com.ripple.app`
| Class | Responsibility |
|---|---|
| `Main` | Composition root (see [architecture.md §4](architecture.md#4-composition-root-object-wiring)). **Not drawn** in the diagram: it is a "system" class that only wires objects together (common-mistakes rule 8). |

### Implementation helpers (in the code, not in the diagram)
Small utilities added while coding. They are not part of the design, so they are not drawn; `DiagramConsistencyTest` allows exactly these three to be missing from the diagram.

| Class | Package | Responsibility |
|---|---|---|
| `InputValidator` | `service` | Shared static checks and parsing (text length, email, phone, numbers). |
| `ValidationException` | `service` | `extends RuntimeException`; carries a message meant for the user. |
| `FormHelper` | `view` | Static helpers shared by the screens: hints in empty fields, a search box and sorting for each table (`selectedModelRow` keeps the selection correct when sorted or filtered), double-click to edit, Enter to save, tooltips and the delete confirmation. |

---

## 4. Key relationships explained

| Relationship | Why it is drawn this way |
|---|---|
| `Donation "*" --> "1" Donor` | Each donation object keeps a reference to its donor; one donor makes many donations. |
| `Donation "*" --> "1" DonationType` | Each donation is classified by exactly one lookup value — this is what makes CR2 (no delete while in use) necessary. |
| `Donor --\|> Person` (and `Volunteer`, `Attendee`, `Beneficiary`), `Person ..\|> Contactable` | **Generalization** for the shared fields, so they are written once (the project's *reusability* goal). The interface stays: communication code depends on `Contactable` (what it needs to send), not on `Person` (how people are stored). |
| `Event "*" -- "*" Volunteer` | Many-to-many, stored in the `event_volunteers` join table. Neither class holds a list of the other; the repositories query the link. |
| `Attendee "*" --> "1" Event` | An attendee row belongs to one event (`eventId`). |
| `DonationService "1" o-- "0..*" DonationObserver` | **Aggregation**, as in the Observer UML of the lab slides: observers are created in `Main` and registered; the service only holds them. Zero observers is valid. |
| `DonationService ..\|> DonationSubject` | `DonationSubject` has a single implementer on purpose: it is the slides' `Subject` interface with `WeatherData` as the one concrete subject. The interface is what lets a test or another subject reuse the observers. |
| `EventService ..\|> EventSubject`, `EventService "1" o-- "0..*" EventObserver` | The same Observer shape a second time, for events. A separate pair of interfaces, because event observers need the event and the change, not a donation. `EventController --> EventService`: the controller saves through the subject, so it cannot forget to notify. |
| `DonationDecorator --\|> Donation`, `DonationDecorator o-- "1" Donation` | A second Decorator, on the donation itself: a decorator **is-a** `Donation` and **has-a** `Donation`. `Donation` is an abstract class, as `Beverage` is in *Head First*, so the decorator extends it and forwards every getter; the repository saves `getBase()` plus the extras and re-wraps them on load with `DonationOptions`. |
| `ReceiptDecorator o-- "1" Receipt` | The heart of Decorator: a decorator **is-a** `Receipt` (realization) and **has-a** `Receipt` (aggregation). |
| `CommunicationService o-- "0..1" CommunicationStrategy` | **Aggregation**, as in the Strategy UML of the lab slides: the context holds at most one current strategy, created elsewhere, and swaps it at runtime. |
| `LookupService o-- LookupRepository`, `DonationService o-- DonorRepository`, `DonationController o-- DonationService`, `VolunteerController o-- VolunteerRepository`, `DonationsPanel o-- DonationController`, `EventsPanel o-- EventController`, `BasicReceipt o-- Donation` | **Aggregation by the course rule**: each uses more than 5 methods of the other (7, 6, 9, 6, 8, 6 and 7). `EventController --> EventRepository` became a plain association once saving moved to `EventService` (5 methods left). Every other field is drawn as a plain association. |
| `DonationService --> "4" DonationFactory` | Association, not aggregation: the service calls only `orderDonation(...)` on its creators. |
| `CashDonationFactory ..> CashDonation : «create»` | Dependency, not association: a creator does not keep the objects it creates. |
| `MainFrame *-- StatusBar`, `MainFrame --> DashboardPanel` (and the other six screens) | **Composition** for the status bar: `MainFrame` creates it (`new StatusBar()`) and it lives only inside the frame. **Association** for the screens: `Main` creates them and passes them in with `addScreen(...)`, so the frame does not create them, and it only calls `refresh()` on them (fewer than 5 methods, so not aggregation). `LookupPanel *-- LookupTablePanel` is composition because `LookupPanel` creates its two tabs. |
| `ApplicationLogger` → itself (static `uniqueInstance`) | The Singleton holds its own only instance in a private static field. |

---

## 5. Pattern views

One small diagram per design pattern (sized for a slide), cut out of the complete diagram above: same class names and members, only what that pattern needs. Each diagram has an **"In the code / Demo / Test"** note and a **"Presentation note"** (the problem, how Ripple solves it, and why not a simple `if/else`).

| Pattern | Rubric | Package | Problem it solves | Section |
|---|---|---|---|---|
| Strategy | 1 | `communication` | Choose Email, SMS or Social at runtime without `if/else` on the channel | 5 |
| Observer | 1 | `observer` + `DonationService`, `EventService` | Several things must happen after a donation is recorded or an event changes, without that code knowing them | 2 |
| Decorator | 1 | `receipt`, `model` | Add optional receipt sections (thank-you, tax info), and optional donation extras (urgent, gift, anonymous), without changing the basic classes | 3 |
| Factory Method | 0.5 | `factory` | Each creator subclass decides which `Donation` subclass to build and validates it; new kinds need no edits | 1 |
| Singleton | 0.5 | `logging` | Exactly one shared application log | 1 |
| MVC | 2 | all | Keep UI, coordination and business rules apart | all, checked in 6 |
| Template Method | 1 | `document`, `receipt` | Certificates and tax statements share one document layout; each only writes its own parts | 3 |
| Adapter | 1 | `communication`, `payment` | Use an outside WhatsApp service whose interface doesn't match ours, without changing it or `CommunicationService`. The card and wallet payments work the same way | 5 |
| Proxy | 1 | `proxy`, `service` | Only an Admin may manage users, without mixing that check into the code that does the work | 1 |
| Command | 1 | `command` | Each change to the distributions is an object, so it can be undone and redone | 2 |
| Facade | 1 | `facade` | One call builds the yearly report, so the screen doesn't need to know four repositories | 6 |
| State | 1 | `state` | What an event allows depends on its stage, without long `if`/`switch` chains | 4 |
### 5.1 Strategy — communication channels

**Roles:** Strategy = `CommunicationStrategy` · Concrete strategies = `EmailStrategy`, `SmsStrategy`, `SocialMediaStrategy` · Context = `CommunicationService` · Clients = `CommunicationController`, `DonorNotificationObserver`.

```mermaid
classDiagram
direction LR
class CommunicationService {
    <<Context>>
    -CommunicationStrategy strategy
    +setStrategy(CommunicationStrategy strategy) void
    +send(Contactable recipient, String subject, String body) DeliveryResult
    +sendToAll(List~? extends Contactable~ recipients, String subject, String body) List~DeliveryResult~
}
class CommunicationStrategy {
    <<interface>>
    +getChannel() ContactChannel
    +addressOf(Contactable recipient) String
    +isValidAddress(String address) boolean
    +send(Message message) DeliveryResult
}
class EmailStrategy {
    <<Strategy>>
    +addressOf(Contactable recipient) String «implements»
    +isValidAddress(String address) boolean «implements»
    +send(Message message) DeliveryResult «implements»
}
class SmsStrategy {
    <<Strategy>>
    +addressOf(Contactable recipient) String «implements»
    +isValidAddress(String address) boolean «implements»
    +send(Message message) DeliveryResult «implements»
}
class SocialMediaStrategy {
    <<Strategy>>
    +addressOf(Contactable recipient) String «implements»
    +isValidAddress(String address) boolean «implements»
    +send(Message message) DeliveryResult «implements»
}
class CommunicationController {
    +sendToGroup(Audience audience, Integer eventId, String channel, String subject, String body) Result
}
class DonorNotificationObserver {
    +update(Donation donation) void «implements»
}
CommunicationService o-- "0..1" CommunicationStrategy : strategy
EmailStrategy ..|> CommunicationStrategy
SmsStrategy ..|> CommunicationStrategy
SocialMediaStrategy ..|> CommunicationStrategy
CommunicationController --> CommunicationService : setStrategy() + sendToAll()
DonorNotificationObserver --> CommunicationService : setStrategy() + send()
```

**How it works:** the user picks "SMS" in the Communication screen → the controller calls `communicationService.setStrategy(strategies.get(SMS))` → `sendToAll(...)` asks the *current* strategy for each recipient's address (`addressOf`), validates it (`isValidAddress`) and sends (`send`). `CommunicationService` never mentions `EmailStrategy`, `SmsStrategy` or `SocialMediaStrategy` by name.
**Honesty note:** all three strategies are simulations; nothing is really sent, they return status `SIMULATED`, and the message log on the Communication screen shows what would have gone out. Core classes never print to the console (common-mistakes rule 9).
**Extending:** a new channel is one new class implementing `CommunicationStrategy`, plus one map entry in `Main`. `SocialMediaStrategy` was added exactly this way: `CommunicationService`, `CommunicationController` and `DonorNotificationObserver` did not change.

- **In the code:** [CommunicationStrategy.java](../src/main/java/com/ripple/communication/CommunicationStrategy.java), [EmailStrategy.java](../src/main/java/com/ripple/communication/EmailStrategy.java), [SmsStrategy.java](../src/main/java/com/ripple/communication/SmsStrategy.java), [SocialMediaStrategy.java](../src/main/java/com/ripple/communication/SocialMediaStrategy.java) and the context [CommunicationService.java](../src/main/java/com/ripple/communication/CommunicationService.java) (`setStrategy(...)`, `send(...)`; no channel `if/else`). The clients pick a strategy from a `Map<ContactChannel, CommunicationStrategy>` built in `Main`: [CommunicationController.java](../src/main/java/com/ripple/controller/CommunicationController.java) and [DonorNotificationObserver.java](../src/main/java/com/ripple/observer/DonorNotificationObserver.java).
- **Demo:** on the Communication screen send a message to *All donors* by Email, then by SMS, then by Social: the message log shows email addresses, then phone numbers, then `@handles`, and people without one are logged as `FAILED: no valid ...`. Record a donation and its thank-you appears in the log on the donor's preferred channel; untick "Notify donors on new donation" and record again: no thank-you.
- **Test:** `src/test/java/com/ripple/communication/CommunicationServiceTest.java` checks that switching Email → SMS changes the address used, that people without a valid address are skipped and logged, the 160-character SMS limit, and that Social reaches donors with a handle (280-character limit); `src/test/java/com/ripple/controller/CommunicationControllerTest.java` covers every group on both channels; `src/test/java/com/ripple/observer/DonorNotificationObserverTest.java` checks the thank-you uses each donor's channel (including Social) and stops after `removeObserver`.

**Presentation note**

- **Problem:** Staff must be able to send a message by Email, SMS or social media, chosen while the app is running. Each channel uses a different address (email, phone number or `@handle`) and has different rules (an SMS is limited to 160 characters, a social media message to 280).
- **How Ripple solves it:** each channel is its own class that implements `CommunicationStrategy`. `CommunicationService` holds the current strategy and calls it, and the screen swaps it with `setStrategy(...)`. The message log is written in one place for every channel.
- **Why not just `if/else`:** with `if (channel == EMAIL) ... else if (channel == SMS) ...` in the service, the controller and the thank-you observer, every new channel would mean editing all of them and re-testing code that already works. With a strategy, a new channel is one new class and nothing else changes; adding Social proved it.

---

### 5.2 Observer — reacting to a new donation or a changed event

**Roles:** Subject = `DonationSubject` / concrete subject `DonationService` · Observer = `DonationObserver` · Concrete observers = `DonationLogObserver`, `ReceiptObserver`, `DonorNotificationObserver`.
**Second subject:** Subject = `EventSubject` / concrete subject `EventService` · Observer = `EventObserver` · Concrete observer = `AttendeeNotificationObserver`.

```mermaid
classDiagram
direction TB
class DonationSubject {
    <<interface>>
    +registerObserver(DonationObserver observer) void
    +removeObserver(DonationObserver observer) void
    +notifyObservers(Donation donation) void
}
class DonationService {
    <<Subject>>
    -List~DonationObserver~ observers
    +recordDonation(DonationMethod method, int donorId, int donationTypeId, DonationRequest request) Donation
    +isRegistered(DonationObserver observer) boolean
}
class DonationObserver {
    <<interface>>
    +update(Donation donation) void
}
class DonationLogObserver {
    <<Observer>>
    +update(Donation donation) void «implements»
}
class ReceiptObserver {
    <<Observer>>
    +update(Donation donation) void «implements»
    +buildReceipt(Donation donation) Receipt
}
class DonorNotificationObserver {
    <<Observer>>
    +update(Donation donation) void «implements»
}
DonationService ..|> DonationSubject
DonationService "1" o-- "0..*" DonationObserver : observers
DonationLogObserver ..|> DonationObserver
ReceiptObserver ..|> DonationObserver
DonorNotificationObserver ..|> DonationObserver
class EventSubject {
    <<interface>>
    +registerObserver(EventObserver observer) void
    +removeObserver(EventObserver observer) void
    +notifyObservers(Event event, String change) void
}
class EventService {
    <<Subject>>
    -List~EventObserver~ observers
    +updateEvent(Event event) boolean
}
class EventObserver {
    <<interface>>
    +update(Event event, String change) void
}
class AttendeeNotificationObserver {
    <<Observer>>
    +update(Event event, String change) void «implements»
}
EventService ..|> EventSubject
EventService "1" o-- "0..*" EventObserver : observers
AttendeeNotificationObserver ..|> EventObserver
```

**How it works:** `recordDonation(...)` saves the donation and then calls `notifyObservers(donation)`, which loops over the list and calls `update(donation)` on each one. This is the **push model** from the slides: the subject hands the new donation to each observer, so no observer has to ask the subject for it. The donation code does not know *what* the observers do.
**Unsubscribe in the app:** the "Notify donors on new donation" checkbox in the Donations screen calls `removeObserver(donorNotifier)` / `registerObserver(donorNotifier)`. Record a donation with it unticked and no message appears in the message log.
**Events:** `EventService.updateEvent(...)` loads the stored event, saves the new one, and only if the **date or location** changed calls `notifyObservers(event, "date changed from ... to ...")`. A new name or description notifies nobody. `AttendeeNotificationObserver` then messages each attendee of that event.
**Link to other patterns:** `ReceiptObserver` uses the Decorator; `DonorNotificationObserver` and `AttendeeNotificationObserver` use the Strategy (the attendee observer tries Email, then SMS, by asking each strategy `isValidAddress(addressOf(attendee))`); `DonationLogObserver` uses the Singleton.

- **In the code:** [DonationSubject.java](../src/main/java/com/ripple/observer/DonationSubject.java), [DonationObserver.java](../src/main/java/com/ripple/observer/DonationObserver.java) and the subject [DonationService.java](../src/main/java/com/ripple/service/DonationService.java) (`registerObserver`, `removeObserver`, `notifyObservers`). The three observers are in `com.ripple.observer` and are attached in `Main`; the "Notify donors on new donation" checkbox in [DonationsPanel.java](../src/main/java/com/ripple/view/DonationsPanel.java) detaches and re-attaches `DonorNotificationObserver`. The event pair is [EventSubject.java](../src/main/java/com/ripple/observer/EventSubject.java), [EventObserver.java](../src/main/java/com/ripple/observer/EventObserver.java), the subject [EventService.java](../src/main/java/com/ripple/service/EventService.java) and [AttendeeNotificationObserver.java](../src/main/java/com/ripple/observer/AttendeeNotificationObserver.java), attached in `Main`.
- **Demo:** register a donor and record an Online donation: open `logs/ripple.log` to see the line written by `DonationLogObserver`, then open *View receipt* (`ReceiptObserver`) and the Communication screen's message log (`DonorNotificationObserver`). Try an In-kind donation with quantity 0: it is rejected and no observer does anything. Untick "Notify donors", record again, and no thank-you is logged. Then on the Events screen register two attendees (one with an email, one with only a phone) and change the event's date: the status bar says attendees were notified, and the Communication log shows one EMAIL and one SMS "Event update". Changing only the name sends nothing.
- **Test:** `src/test/java/com/ripple/service/DonationServiceTest.java` checks that an attached observer is notified, a detached one is not, attaching twice notifies once, a failing observer does not stop the others, and bad input notifies nobody; `src/test/java/com/ripple/observer/DonationLogObserverTest.java` checks the log line; `src/test/java/com/ripple/service/EventServiceTest.java` checks that only a new date or location notifies, with the change in words; `src/test/java/com/ripple/observer/AttendeeNotificationObserverTest.java` checks Email first, SMS as fallback, and that someone with neither is logged as failed.

**Presentation note**

- **Problem:** after a donation is saved, several things must happen (write the log, build the receipt, thank the donor) and the list will grow. The same is true when an event moves to a new date or place: its attendees must be told. `DonationService` should not have to know about them, and staff must be able to switch one off.
- **How Ripple solves it:** `DonationService` is the subject: it keeps a list of `DonationObserver`s and calls `update(...)` on each after saving. `Main` attaches the observers, and the checkbox attaches or detaches one while the app runs. `EventService` does the same for events, so the project description's own example ("when an event is updated") is covered.
- **Why not just `if/else`:** calling `writeLog(d); buildReceipt(d); sendThankYou(d);` inside `recordDonation` ties the service to every feature, turns "stop thanking donors" into a flag inside the service, and means each new reaction edits the service. With observers the service knows none of them, and a test can attach a counting observer.

---

### 5.3 Decorator — receipts and donation extras

**Roles:** Component = `Receipt` · Concrete component = `BasicReceipt` · Decorator = `ReceiptDecorator` · Concrete decorators = `ThankYouMessageDecorator`, `TaxInformationDecorator`.
**Second family, on the donation itself:** Component = `Donation` · Concrete components = the four kinds of donation · Decorator = `DonationDecorator` · Concrete decorators = `UrgentDonation`, `GiftDonation`, `AnonymousDonation`.

```mermaid
classDiagram
direction TB
class Receipt {
    <<interface>>
    +render() String
}
class BasicReceipt {
    <<Component>>
    -Donation donation
    +render() String «implements»
}
class ReceiptDecorator {
    <<abstract>>
    #Receipt wrapped
    #ReceiptDecorator(Receipt wrapped)
    +render() String «implements»
}
class ThankYouMessageDecorator {
    <<Decorator>>
    -String donorName
    +render() String «overrides»
}
class TaxInformationDecorator {
    <<Decorator>>
    -Donation donation
    +render() String «overrides»
}
BasicReceipt ..|> Receipt
ReceiptDecorator ..|> Receipt
ReceiptDecorator o-- "1" Receipt : wrapped
ThankYouMessageDecorator --|> ReceiptDecorator
TaxInformationDecorator --|> ReceiptDecorator
class Donation {
    <<abstract>>
    +describe()* String
    +getDonorDisplayName() String
    +isUrgent() boolean
    +getHonoree() String
}
class CashDonation {
    -double amount
    +describe() String «implements»
}
class DonationDecorator {
    <<abstract>>
    #Donation wrapped
    #DonationDecorator(Donation wrapped)
    +describe() String «implements»
    +getMethod() DonationMethod «implements»
    +getValue() double «implements»
    +getReceiptNumber() String «overrides»
    +isTaxDeductible() boolean «overrides»
    +getBase() Donation «overrides»
    +getDonorDisplayName() String «overrides»
    +isUrgent() boolean «overrides»
    +getHonoree() String «overrides»
    +isAnonymous() boolean «overrides»
    +getOptions() List~String~ «overrides»
}
class UrgentDonation {
    <<Decorator>>
    +isUrgent() boolean «overrides»
    +describe() String «overrides»
    +getOptions() List~String~ «overrides»
}
class GiftDonation {
    <<Decorator>>
    -String honoree
    +describe() String «overrides»
    +getOptions() List~String~ «overrides»
}
class AnonymousDonation {
    <<Decorator>>
    +getDonorDisplayName() String «overrides»
    +getOptions() List~String~ «overrides»
}
CashDonation --|> Donation
DonationDecorator --|> Donation
DonationDecorator o-- "1" Donation : wrapped
UrgentDonation --|> DonationDecorator
GiftDonation --|> DonationDecorator
AnonymousDonation --|> DonationDecorator
```

**How it works:** each decorator's `render()` returns `wrapped.render()` plus its own section. `ReceiptObserver` builds the chain at runtime:

```text
Receipt receipt = new ThankYouMessageDecorator(new BasicReceipt(donation), donor.getName());
if (donation.isTaxDeductible()) {
    receipt = new TaxInformationDecorator(receipt, donation);   // CR4
}
String text = receipt.render();
```

`BasicReceipt` has no `if (showTax)` flag and is never edited to add sections — that is the point of the pattern.

**Donation extras:** when a donation is recorded, the creator builds the plain donation (Factory Method) and `DonationOptions.decorate(...)` wraps it in one decorator per ticked extra, always in the same order:

```text
Donation donation = new CashDonation(...);                 // made by CashDonationFactory
donation = new GiftDonation(donation, "Hana Ali");          // "... (gift in honor of Hana Ali)"
donation = new UrgentDonation(donation);                    // "URGENT: ..."
donation = new AnonymousDonation(donation);                 // shown as "Anonymous donor"
donation.describe();  // "URGENT: Cash donation of EGP 500.00 (gift in honor of Hana Ali)"
```

Each decorator overrides only what it changes and forwards the rest (`getValue()`, `getId()`, the receipt number…) to the donation it wraps. `getBase()` reaches the plain donation, which the repository needs to save its own fields. Anonymous changes only the *display* name: `getDonor()` is still the real donor, so they still get their own receipt and thank-you. Same idea as the course lab's pizza toppings (`Pizza` / `ToppingDecorator`).

- **In the code:** [BasicReceipt.java](../src/main/java/com/ripple/receipt/BasicReceipt.java), [ReceiptDecorator.java](../src/main/java/com/ripple/receipt/ReceiptDecorator.java), [ThankYouMessageDecorator.java](../src/main/java/com/ripple/receipt/ThankYouMessageDecorator.java), [TaxInformationDecorator.java](../src/main/java/com/ripple/receipt/TaxInformationDecorator.java). The chain is built in [ReceiptObserver.java](../src/main/java/com/ripple/observer/ReceiptObserver.java), method `buildReceipt(...)`. Donation extras: [DonationDecorator.java](../src/main/java/com/ripple/extras/DonationDecorator.java), [UrgentDonation.java](../src/main/java/com/ripple/extras/UrgentDonation.java), [GiftDonation.java](../src/main/java/com/ripple/extras/GiftDonation.java), [AnonymousDonation.java](../src/main/java/com/ripple/extras/AnonymousDonation.java), wrapped by [DonationOptions.java](../src/main/java/com/ripple/extras/DonationOptions.java).
- **Demo:** on the Donations screen, record a *Zakat* donation, select it and click "View receipt" (has a tax section); record a *Food Supplies* donation and view it (no tax section). Then record a donation with **Urgent** and **Anonymous** ticked and "In honor of" filled in: it appears at the top of the list as "Anonymous donor" with Extras "Gift, Urgent, Anonymous", and its receipt's Details line reads "URGENT: … (gift in honor of …)".
- **Test:** `src/test/java/com/ripple/receipt/ReceiptDecoratorTest.java` checks that `BasicReceipt` has neither section and that each decorator adds only its own; `src/test/java/com/ripple/observer/ReceiptObserverTest.java` checks that tax information is attached only when the donation type is tax-deductible; `src/test/java/com/ripple/extras/DonationDecoratorTest.java` checks each donation decorator alone and stacked, that the id and value pass through, and the fixed wrapping order; `DonationRepositoryTest` checks that extras survive saving and loading.

**Presentation note**

- **Problem:** every receipt has the basic facts, but the thank-you line and the tax section are optional, and in the same way a donation may be urgent, a gift, anonymous, or any mix of the three (8 combinations, which would be 8 × 4 subclasses of `Donation`), and the tax section only applies to tax-deductible donation types (CR4). More extras may follow.
- **How Ripple solves it:** `BasicReceipt` prints only the basic facts. `ThankYouMessageDecorator` and `TaxInformationDecorator` each wrap a `Receipt` and add their own section, and `ReceiptObserver` wraps the ones that apply at run time.
- **Why not just `if/else`:** one `Receipt` class with `showThanks` / `showTax` flags and `if` blocks has to be edited for every new section, and the number of combinations grows with every flag. With decorators the sections are stacked in any combination, and the basic receipt never changes. The donation extras work the same way: none of the four donation classes was edited to add them.

---

### 5.4 Factory Method — creating donations

**Roles (as in the lab's `PizzaStore` example):** Creator = `DonationFactory` (abstract, like `PizzaStore`) · Concrete Creators = `CashDonationFactory`, `OnlineDonationFactory`, `InKindDonationFactory`, `ChequeDonationFactory` (like `NYPizzaStore`) · Product = `Donation` (like `Pizza`) · Concrete Products = `CashDonation`, `OnlineDonation`, `InKindDonation`, `ChequeDonation` · Clients = `DonationService` (new donations) and `DonationRepository` (rows from the database).

```mermaid
classDiagram
direction TB
class DonationFactory {
    <<abstract>>
    +orderDonation(Donor donor, DonationType type, DonationRequest request) Donation
    #createDonation(Donor donor, DonationType type, DonationRequest request, LocalDateTime createdAt)* Donation
    +getMethod()* DonationMethod
}
class CashDonationFactory {
    <<ConcreteCreator>>
    #createDonation(...) Donation «implements»
    +getMethod() DonationMethod «implements»
}
class OnlineDonationFactory {
    <<ConcreteCreator>>
    #createDonation(...) Donation «implements»
    +getMethod() DonationMethod «implements»
}
class InKindDonationFactory {
    <<ConcreteCreator>>
    #createDonation(...) Donation «implements»
    +getMethod() DonationMethod «implements»
}
class ChequeDonationFactory {
    <<ConcreteCreator>>
    #createDonation(...) Donation «implements»
    +getMethod() DonationMethod «implements»
}
class Donation {
    <<abstract>>
    +getMethod()* DonationMethod
    +getValue()* double
    +describe()* String
}
class CashDonation {
    -double amount
}
class OnlineDonation {
    -double amount
    -String transactionReference
}
class InKindDonation {
    -String itemDescription
    -int quantity
    -double estimatedValue
}
class ChequeDonation {
    -double amount
    -String chequeNumber
}
class DonationService {
    +recordDonation(DonationMethod method, int donorId, int donationTypeId, DonationRequest request) Donation
}
class DonationRepository {
    +findAll() List~Donation~
}
CashDonationFactory --|> DonationFactory
OnlineDonationFactory --|> DonationFactory
InKindDonationFactory --|> DonationFactory
ChequeDonationFactory --|> DonationFactory
CashDonation --|> Donation
OnlineDonation --|> Donation
InKindDonation --|> Donation
ChequeDonation --|> Donation
DonationFactory ..> Donation : «create»
CashDonationFactory ..> CashDonation : «create»
OnlineDonationFactory ..> OnlineDonation : «create»
InKindDonationFactory ..> InKindDonation : «create»
ChequeDonationFactory ..> ChequeDonation : «create»
DonationService --> "4" DonationFactory : factories
DonationRepository --> "4" DonationFactory : rows from DB
```

**How it works:** `orderDonation(...)` is the fixed workflow, like `orderPizza()`: it checks the donor, the type and the details, stamps the time (CR3), and then calls the **factory method** `createDonation(...)`. It is `final`, so subclasses decide *what* is created but never change the steps (the Hollywood principle: "don't call us, we'll call you"). Each Concrete Creator builds its own subclass and checks only its own fields (online needs a transaction reference, in-kind needs a quantity > 0, a cheque needs a cheque number). `Main` puts the four creators in a `Map<DonationMethod, DonationFactory>`, and the service picks one with `factories.get(method)`, so nowhere in the app is there an `if/else` or `switch` on the method. Callers only ever see `Donation`, so receipts, tables and the dashboard total use `getValue()` polymorphically.

**Open for extension, closed for modification:** cheques were added later with exactly two new classes (`ChequeDonation` and `ChequeDonationFactory`) and one line in `Main`. `DonationFactory`, `DonationService` and `DonationRepository` did not change.

- **In the code:** [DonationFactory.java](../src/main/java/com/ripple/factory/DonationFactory.java) (`orderDonation` and the abstract `createDonation`), the four creators next to it in `com.ripple.factory`, and the creators map in `Main`. Products are in `com.ripple.model`.
- **Demo:** on the Donations screen choose each method in turn: the form shows only that method's fields (Cheque shows "Cheque no."). Record a Cheque donation, restart the app and it is still listed as Cheque (rebuilt by `ChequeDonationFactory`). Try an in-kind donation with quantity 0 to see its creator reject it.
- **Test:** `src/test/java/com/ripple/factory/DonationFactoryTest.java` checks that each creator makes its own subclass and reports its method, that `orderDonation` is `final`, that invalid details and missing donor or type are rejected, and that stored timestamps are kept; `src/test/java/com/ripple/repository/DonationRepositoryTest.java` saves a cheque and loads it back as a `ChequeDonation`.

**Presentation note**

- **Problem:** the four donation kinds need different fields and rules (an amount above 0; online needs a transaction reference; a cheque needs a cheque number; in-kind needs an item and a quantity above 0). Donations are created in more than one place (when recording and when loading rows), an invalid one must never exist, and new kinds will be added.
- **How Ripple solves it:** the abstract creator `DonationFactory` owns the steps every donation goes through; each subclass implements one factory method, `createDonation(...)`, for its own kind. Callers hold a `DonationFactory`, call `orderDonation(...)` and receive a `Donation`; they never name a concrete class.
- **Why not a single `switch` (Simple Factory) or `if/else`:** a `switch (method)` must be edited, and everything around it re-tested, for every new kind. With the Factory Method, a new kind is a new product and a new creator; existing code stays closed for modification. This is how cheques were added.

---

### 5.5 Singleton — application logger

**Role:** Singleton = `ApplicationLogger`. Written to by `DonationLogObserver`, `DonationService` and every controller that changes data; read by `DashboardController` (recent entries).

```mermaid
classDiagram
class ApplicationLogger {
    <<Singleton>>
    -ApplicationLogger uniqueInstance$
    -Path logFile
    -Deque~String~ recentEntries
    -ApplicationLogger()
    +getInstance()$ ApplicationLogger
    +info(String message) void
    +error(String message) void
    +getRecentEntries(int limit) List~String~
}
class DonationLogObserver {
    +update(Donation donation) void «implements»
}
class DashboardController {
    +getSummary() DashboardSummary
}
ApplicationLogger --> ApplicationLogger : uniqueInstance
DonationLogObserver --> ApplicationLogger : info()
DashboardController --> ApplicationLogger : getRecentEntries()
```

**How it works:** the constructor is `private`, so no other class can call `new ApplicationLogger()`. The single instance is created when the class is loaded (`private static final ApplicationLogger uniqueInstance = new ApplicationLogger();`), which the JVM guarantees happens once, so it is thread-safe without `synchronized`. This is **Option B (eager instantiation)** from the lab slides; Option A would be a `synchronized getInstance()` with lazy creation. The trade-off of Option B is that the logger exists even if nothing logs, which costs nothing here because Ripple logs "Ripple started" on every launch.
**Why this class deserves to be a Singleton:** there is one log file (`logs/ripple.log`) and one recent-activity feed on the Dashboard. Two logger objects would write the same file independently and each would see only half the activity.
**Why nothing else is a Singleton:** `Database` and the services are passed through constructors so tests can give each one its own temporary database.

- **In the code:** [ApplicationLogger.java](../src/main/java/com/ripple/logging/ApplicationLogger.java): the private constructor, `uniqueInstance` and `getInstance()`. Used by `Main` ("Ripple started"), every controller that changes data (each add, update, delete or send), `DonationService` (an observer that fails) and `DonationLogObserver` (every donation), and read by `DashboardController` for the Dashboard's "Recent activity".
- **Demo:** add or delete a lookup value, then open `logs/ripple.log` and show the new line. Point out that `new ApplicationLogger()` does not compile outside the class.
- **Test:** `src/test/java/com/ripple/logging/ApplicationLoggerTest.java` checks that `getInstance()` returns the same object every time and that entries come back newest first; `src/test/java/com/ripple/controller/DashboardControllerTest.java` checks that the Dashboard's recent activity comes from the logger, newest first.

**Presentation note**

- **Problem:** there is one log file and one "recent activity" list. If each class made its own logger, each would write the same file independently and keep only part of the recent entries, so the Dashboard would show only a fraction of what happened.
- **How Ripple solves it:** `ApplicationLogger` has a private constructor and a static `getInstance()`, so every class gets the same object. The file and the Dashboard's feed see everything. The instance is created when the class loads, which Java guarantees is thread-safe.
- **Why not the obvious shortcut:** `new ApplicationLogger()` in every class gives several loggers with partial histories, and a public static field that anyone can replace gives no guarantee of one. It is the only Singleton on purpose: `Database` and the services are passed through constructors so each test can use its own temporary database.

---

### 5.6 MVC — layers

```mermaid
classDiagram
direction LR
class DonationsPanel {
    <<View>>
    +refresh() void «implements»
}
class LookupTablePanel {
    <<View>>
    +refresh() void «implements»
}
class DonationController {
    <<Controller>>
    +saveDonor(Integer id, String name, String email, String phone, String socialHandle, String channel) Result
    +recordDonation(int donorId, int typeId, String method, ...) Result
}
class LookupController {
    <<Controller>>
    +save(LookupKind kind, Integer id, String name, String description, boolean taxDeductible) Result
    +delete(LookupKind kind, int id) Result
}
class DonationService {
    <<Model · service>>
    +recordDonation(DonationMethod method, int donorId, int donationTypeId, DonationRequest request) Donation
}
class LookupService~T~ {
    <<Model · service>>
    +add(T entry) T
    +delete(int id) void
}
class DonationRepository {
    <<Model · repository>>
    +insert(Donation donation) Donation
    +findAll() List~Donation~
}
class LookupRepository~T~ {
    <<Model · repository>>
    +insert(T entry) T
    +countUsages(int id) int
}
class Donation {
    <<Model · entity>>
    +getValue()* double
    +describe()* String
}
class Result {
    <<record>>
    +boolean success
    +String message
}
DonationsPanel o-- DonationController : user action
LookupTablePanel --> LookupController : user action
DonationController ..> Result : returns
LookupController ..> Result : returns
DonationController o-- DonationService
LookupController --> LookupService
DonationService --> DonationRepository
LookupService o-- LookupRepository
DonationRepository ..> Donation
```

**Rule:** arrows only point to the right. A view never imports a repository or `java.sql`; a service never imports Swing. Full explanation in [architecture.md](architecture.md#2-mvc-with-a-thin-service-layer).

- **In the code:** one package per layer: [view](../src/main/java/com/ripple/view) (Swing screens), [controller](../src/main/java/com/ripple/controller), and the model in `service`, `repository`, `model` and the pattern packages. Example: `DashboardPanel` → `DashboardController` → the five repositories and the logger → `DashboardSummary` back to the panel.
- **Demo:** run `grep -rlE "import (java\.sql|com\.ripple\.repository)" src/main/java/com/ripple/view` and show that it prints nothing, then open `DashboardPanel.java` and show that it only imports a controller.
- **Test:** `src/test/java/com/ripple/ArchitectureRulesTest.java` fails the build if a view imports `java.sql` or a repository, if model, controller or pattern classes import Swing, if anything outside the views refers to the view package, or if a class has no Javadoc.

**Presentation note**

- **Problem:** if the screen, the rules and the SQL all sit in a button's click code, a rule such as "no duplicate lookup names" cannot be tested without opening a window, and two screens that need the same rule would each copy it.
- **How Ripple solves it:** views only show things and call a controller; controllers turn text into typed values and return a `Result` for the status bar; services and repositories hold the rules and the SQL. Arrows only point one way, and a test enforces it.
- **Why not just one big class per screen:** every change would touch the UI, the rules and the database at once, and none of it could be tested on its own. Here a rule is tested with a plain JUnit test and a screen can be redrawn without touching the rules.

---

### 5.7 Command — recording and removing distributions

```mermaid
classDiagram
direction LR
class Command {
    <<interface>>
    +execute() void
    +undo() void
    +describe() String
}
class CommandHistory {
    +execute(Command command) void
    +undo() Command
    +redo() Command
}
class RecordDistributionCommand {
    +execute() void «implements»
    +undo() void «implements»
    +describe() String «implements»
}
class RemoveDistributionCommand {
    +execute() void «implements»
    +undo() void «implements»
    +describe() String «implements»
}
class DistributionService
DistributionController --> CommandHistory : sends commands
CommandHistory --> Command : executes or undoes
RecordDistributionCommand ..|> Command
RemoveDistributionCommand ..|> Command
RecordDistributionCommand --> DistributionService
RemoveDistributionCommand --> DistributionService
```

`CommandHistory` moves an action between stacks after it succeeds. The record command remembers the saved id. The remove command remembers the deleted row and restores it with the same id, so undoing the earlier record command can still find that row.

---

### 5.8 Template Method — volunteer certificates and tax statements

```mermaid
classDiagram
direction TB
class OrganizationDocument {
    <<abstract>>
    +render() String
    #title() String
    #recipient() String
    #body() String
    #summary() String
    #footer() String
}
class VolunteerCertificate {
    #title() String «implements»
    #recipient() String «implements»
    #body() String «implements»
    #summary() String «implements»
    #footer() String «overrides»
}
class TaxStatement {
    #title() String «implements»
    #recipient() String «implements»
    #body() String «implements»
    #summary() String «implements»
}
VolunteerCertificate --|> OrganizationDocument
TaxStatement --|> OrganizationDocument
```

- **In the code:** `document/OrganizationDocument.java` (`final render()`), `document/VolunteerCertificate.java`, `receipt/TaxStatement.java`.
- **Demo:** Volunteers → *Hours & certificate* → log 3 and 5 hours → *View certificate* (total 8). Then Donations → *Donors* → tax statement. Both come from the same `render()`.
- **Test:** `OrganizationDocumentTest` (step order, optional footer, `render()` is final), `VolunteerServiceTest`, `TaxStatementTest`.

**Presentation note**

- **Problem:** a certificate and a tax statement are both "title, who it's for, main content, closing figure". Copying that layout into each class lets them drift apart.
- **How Ripple solves it:** `OrganizationDocument.render()` is `final` and fixes the order. Subclasses only write the steps. `footer()` is a hook that is empty unless a subclass overrides it (the certificate adds a signature line).
- **Why not Strategy:** Template Method changes single steps by inheritance and keeps the order fixed. Strategy swaps a whole algorithm by composition.

---

### 5.9 Adapter — WhatsApp through an outside service

**Roles:** Target = `CommunicationStrategy` · Adapter = `WhatsAppAdapter` · Adaptee = `WhatsAppGateway` · Client = `CommunicationService`.

```mermaid
classDiagram
direction LR
class CommunicationService {
    <<Context>>
    +setStrategy(CommunicationStrategy strategy) void
    +send(Contactable recipient, String subject, String body) DeliveryResult
}
class CommunicationStrategy {
    <<interface>>
    +getChannel() ContactChannel
    +addressOf(Contactable recipient) String
    +isValidAddress(String address) boolean
    +send(Message message) DeliveryResult
}
class WhatsAppAdapter {
    <<Adapter>>
    -WhatsAppGateway gateway
    +send(Message message) DeliveryResult «implements»
    ~toInternational(String phone)$ String
    ~toText(String subject, String body)$ String
}
class WhatsAppGateway {
    <<Adaptee>>
    +pushText(String internationalNumber, String text) int
}
CommunicationService o-- "0..1" CommunicationStrategy : strategy
WhatsAppAdapter ..|> CommunicationStrategy
WhatsAppAdapter --> "1" WhatsAppGateway : adaptee
```

**How it works:** `CommunicationService` calls `send(message)` on its current strategy, as it always has. When that strategy is `WhatsAppAdapter`, the adapter turns `01012345678` into `+201012345678`, puts the subject on the first line of one text, calls `gateway.pushText(number, text)`, and turns the code it gets back (`0` sent, `1` bad number, `2` bad text) into a `DeliveryResult`.

- **In the code:** [WhatsAppAdapter.java](../src/main/java/com/ripple/communication/WhatsAppAdapter.java), [WhatsAppGateway.java](../src/main/java/com/ripple/communication/WhatsAppGateway.java), and one map entry in `Main`. `CommunicationService` did not change. Event reminders: [ReminderService.java](../src/main/java/com/ripple/service/ReminderService.java).
- **Demo:** give a donor the preferred channel WhatsApp and record a donation: the thank-you is in the message log on WhatsApp. On the Communication screen send to *All donors* by WhatsApp, then use *Remind an event's attendees* with WhatsApp.
- **Test:** `WhatsAppAdapterTest` (number format, joined text, every gateway code), `DonorNotificationObserverTest` (a WhatsApp donor's thank-you), `ReminderServiceTest` and `CommunicationControllerTest` (reminders).

**Presentation note**

- **Problem:** we want to send WhatsApp messages through an outside service. Its method is `pushText(internationalNumber, text)` and it answers with a number code, but Ripple expects a `CommunicationStrategy` with `send(Message)` that returns a `DeliveryResult`. We can't change the outside code.
- **How Ripple solves it:** `WhatsAppAdapter` implements the interface Ripple expects and holds the gateway. It translates each call and each answer. To Ripple it is just one more channel.
- **Why not change `CommunicationService`:** adding `if (channel == WHATSAPP) gateway.pushText(...)` would put one vendor's details in the class every channel shares, and it would break again with the next vendor. With the adapter, the outside code and `CommunicationService` both stay as they are.
- **Adapter or Strategy:** `WhatsAppAdapter` is also one of the strategies, because it implements `CommunicationStrategy`. The Strategy pattern lets the screen swap channels. The Adapter pattern is how this one channel can use code with a different interface.

**The same pattern in the payment module**

**Roles:** Target = `PaymentProcessor` · Adapters = `CardPaymentAdapter`, `WalletPaymentAdapter` · Adaptees = `CardGateway`, `WalletGateway` · Client = `PaymentService`.

```mermaid
classDiagram
direction LR
class PaymentService {
    <<Client>>
    +payForDonation(int donorId, int donationTypeId, double amount, PaymentDetails details, DonationOptions options) Donation
}
class PaymentProcessor {
    <<interface>>
    +getMethod() PaymentMethod
    +check(PaymentDetails details) void
    +charge(PaymentDetails details, double amount) PaymentResult
    +refund(String reference) boolean
}
class CardPaymentAdapter {
    <<Adapter>>
    -CardGateway gateway
    +check(PaymentDetails details) void «implements»
    +charge(PaymentDetails details, double amount) PaymentResult «implements»
    +refund(String reference) boolean «implements»
}
class CardGateway {
    <<Adaptee>>
    +authorize(String cardNumber, int month, int year, String cvv, long piastres) String
    +reverse(String reference) boolean
}
class WalletPaymentAdapter {
    <<Adapter>>
    -WalletGateway gateway
    +check(PaymentDetails details) void «implements»
    +charge(PaymentDetails details, double amount) PaymentResult «implements»
    +refund(String reference) boolean «implements»
}
class WalletGateway {
    <<Adaptee>>
    +transfer(String internationalNumber, String oneTimeCode, BigDecimal pounds) long
    +cancel(long transferNumber) boolean
}
PaymentService --> "2" PaymentProcessor : processors
CardPaymentAdapter ..|> PaymentProcessor
WalletPaymentAdapter ..|> PaymentProcessor
CardPaymentAdapter --> "1" CardGateway : adaptee
WalletPaymentAdapter --> "1" WalletGateway : adaptee
```

**How it works:** the card company wants piastres and answers with text (`APPROVED:...` or an error). The wallet company wants a `+20` number and answers with a transfer number or a negative code. Each adapter translates its own company, so `PaymentService` only sees `charge(details, amount)` and a `PaymentResult`. It checks the donation first, then charges, then records the donation with the payment's reference. A declined payment records no donation, and a payment whose donation can't be saved is refunded. Everything is simulated, and only the last 4 digits of an account are saved.

- **In the code:** `payment/`, [PaymentService.java](../src/main/java/com/ripple/service/PaymentService.java), and one map in `Main`.
- **Demo:** Donations → method *Online* → pay with test card `4242 4242 4242 4242`, any future expiry and any CVV. Then try `4000 0000 0000 0002`, which is declined. Both are in the *Payments* tab.
- **Test:** `PaymentAdaptersTest`, `PaymentControllerTest`.

---

### 5.10 Facade — the yearly impact report

**Roles:** Facade = `ImpactReportFacade` · Subsystems = the donation, event, distribution and volunteer-hours repositories · Result = `ImpactReport` · Client = `ReportController`.

```mermaid
classDiagram
direction LR
class ReportController {
    +buildReport(String year) ReportOutcome
}
class ImpactReportFacade {
    <<Facade>>
    +buildReport(int year) ImpactReport
}
class ImpactReport {
    <<record>>
}
class DonationRepository {
    <<Subsystem>>
    +countInYear(int year) int
    +totalValueInYear(int year) double
    +totalValueByTypeInYear(int year) Map~String, Double~
}
class EventRepository {
    <<Subsystem>>
    +countInYear(int year) int
    +countCompletedInYear(int year) int
    +countRegisteredInYear(int year) int
    +countAttendedInYear(int year) int
}
class DistributionRepository {
    <<Subsystem>>
    +countInYear(int year) int
    +totalValueInYear(int year) double
    +beneficiariesHelpedInYear(int year) int
}
class VolunteerHoursRepository {
    <<Subsystem>>
    +totalHoursInYear(int year) double
}
ReportController --> "1" ImpactReportFacade : one call
ImpactReportFacade --> DonationRepository
ImpactReportFacade --> EventRepository
ImpactReportFacade --> DistributionRepository
ImpactReportFacade --> VolunteerHoursRepository
ImpactReportFacade ..> ImpactReport : «create»
```

**How it works:** `ReportController` checks that the user is an Admin and that the year is valid, then calls `buildReport(year)` once. The facade asks the four repositories for that year's figures and returns them in one `ImpactReport`. The screen and the controller never see the repositories.

- **In the code:** [ImpactReportFacade.java](../src/main/java/com/ripple/facade/ImpactReportFacade.java), [ImpactReport.java](../src/main/java/com/ripple/facade/ImpactReport.java), [ReportController.java](../src/main/java/com/ripple/controller/ReportController.java), [ReportsPanel.java](../src/main/java/com/ripple/view/ReportsPanel.java).
- **Demo:** Reports → *Build report* for this year. Add a donation, a distribution and some volunteer hours, then build it again: the numbers change. The controller makes one call to the facade.
- **Test:** `ImpactReportFacadeTest` (known year, other years not counted, empty year gives zeros, new data shows up) and `ReportControllerTest` (Admin only, bad year, one call to the facade).

**Presentation note**

- **Problem:** the yearly report needs figures from donations, events, distributions and volunteer hours. If the screen or the controller asked each repository itself, it would depend on all of them and every new figure would change it.
- **How Ripple solves it:** `ImpactReportFacade` is the one class that talks to those repositories. The controller gives it a year and gets back one `ImpactReport`. The facade only collects and combines; the rules stay in the services.
- **Why not just call the repositories from the controller:** the controller would have to know four classes and how to combine them, and the same code would be copied into any other screen that wants a report.
- **Facade or Adapter:** an Adapter changes an interface into one we already expect (`WhatsAppAdapter`). A Facade gives a simpler interface to many classes.

### 5.11 Proxy — user management for Admins only

**Roles:** Subject = `UserManagement` · Real Subject = `UserService` · Proxy = `UserManagementProxy` · Client = `UserController`.

```mermaid
classDiagram
direction LR
class UserController {
    <<Client>>
}
class UserManagement {
    <<interface>>
    +listUsers() List~User~
    +addUser(String username, char[] password, UserRole role) User
    +changeRole(int userId, UserRole role) User
    +setActive(int userId, boolean active) User
    +resetPassword(int userId, char[] newPassword) void
}
class UserManagementProxy {
    <<Proxy>>
    -UserManagement realUsers
    -Session session
    -requireAdmin(String action) void
    +listUsers() List~User~ «implements»
    +addUser(String username, char[] password, UserRole role) User «implements»
    +changeRole(int userId, UserRole role) User «implements»
    +setActive(int userId, boolean active) User «implements»
    +resetPassword(int userId, char[] newPassword) void «implements»
}
class UserService {
    <<Real Subject>>
    +listUsers() List~User~ «implements»
    +addUser(String username, char[] password, UserRole role) User «implements»
    +changeRole(int userId, UserRole role) User «implements»
    +setActive(int userId, boolean active) User «implements»
    +resetPassword(int userId, char[] newPassword) void «implements»
}
class Session {
    +isAdmin() boolean
}
UserController --> "1" UserManagement
UserManagementProxy ..|> UserManagement
UserService ..|> UserManagement
UserManagementProxy --> "1" UserService : realUsers
UserManagementProxy --> "1" Session : checks isAdmin()
```

**How it works:** `Main` gives `UserController` a `UserManagementProxy` that wraps the real `UserService`. Every call first asks the `Session` whether an Admin is logged in. If so, the proxy passes the call on unchanged. If not, it logs the attempt and throws a `ValidationException`, which becomes a red message, and `UserService` is never called.

- **Why the `realUsers` arrow points at `UserService`:** the field is declared as the interface (`UserManagement realUsers`), but the object in it is always the real `UserService` (`Main` passes it in). The arrow shows that the proxy knows its Real Subject, as in the textbook Proxy diagram.
- **In the code:** [UserManagement.java](../src/main/java/com/ripple/service/UserManagement.java), [UserManagementProxy.java](../src/main/java/com/ripple/proxy/UserManagementProxy.java), [UserService.java](../src/main/java/com/ripple/service/UserService.java), [UserController.java](../src/main/java/com/ripple/controller/UserController.java), [Session.java](../src/main/java/com/ripple/service/Session.java), [UsersPanel.java](../src/main/java/com/ripple/view/UsersPanel.java).
- **Demo:** log in as Admin and add a Staff user. Log in as them: Users and Reports are gone from the sidebar. The proxy test shows that a Staff user is refused even without the screen.
- **Test:** `UserManagementProxyTest` (Admin passed on, Staff and logged out refused, the real service never called, refusals logged) and `UserControllerTest`.

**Presentation note**

- **Problem:** only an Admin may manage users. Hiding the Users button isn't security, because any other code could still call the service.
- **How Ripple solves it:** the proxy is the only `UserManagement` the controller gets, so every call passes the check. `UserService` only has the user rules, and the proxy only has the access rule.
- **Why not an `if` inside `UserService`:** the check would be repeated in every method next to rules it has nothing to do with, and creating the demo Admin before anyone is logged in would need a way around it.
- **Proxy or Decorator:** both wrap an object with the same interface. A Proxy **controls access** and may never call the real object. A Decorator (`ReceiptDecorator`) always calls it and **adds** something.

### 5.12 State — event stages, tickets and attendance

`EventService` reloads the saved stage before each action. The Events screen uses the same permissions
to enable controls. Cancellation invokes the existing attendee observer after the stage is saved.

```mermaid
classDiagram
class EventState {
    <<interface>>
    +nextStages() Set~EventStatus~
    +canEdit() boolean
    +canRegister() boolean
    +canMarkAttendance() boolean
    +canAssignVolunteers() boolean
}
class EventLifecycle {
    <<Context>>
    +transitionTo(EventStatus target) void
}
PlannedState ..|> EventState
OpenState ..|> EventState
OngoingState ..|> EventState
CompletedState ..|> EventState
CancelledState ..|> EventState
EventLifecycle --> "1" EventState : current
EventService ..> EventLifecycle : checks actions
VolunteerService ..> EventLifecycle : checks stage
EventController ..> EventLifecycle : reads permissions
Event --> EventStatus : persisted stage
```
