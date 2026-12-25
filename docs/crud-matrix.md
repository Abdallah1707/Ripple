# Ripple — CRUD Matrix

> Which **function** **C**reates, **R**eads, **U**pdates or **D**eletes which **entity**.
> Sections 1 to 4 cover the Donations module, the one complete module required for Phase 1. Section 5 covers the tables added in Phase 2. Every module uses the same layers (see [architecture.md](architecture.md)).

Related: [class-diagram.md](class-diagram.md) (classes and patterns) · [README](../README.md) (requirements)

---

## 1. The Donations matrix

Rows are the functions a staff member can use on the **Donations** screen (three tabs: *Donations*, *Donors* and *Payments*). Columns are the entities (database tables) the module touches.

| # | Function (user requirement) | Donor | Donation | DonationType | Receipt | MessageLog |
|---|---|:---:|:---:|:---:|:---:|:---:|
| F1 | Register a donor (*Donors* tab → Add) | **C** | | | | |
| F2 | View the list of donors (*Donors* table, donor drop-down) | **R** | | | | |
| F3 | Edit a donor (*Donors* tab → Update) | **R U** | | | | |
| F4 | Delete a donor (*Donors* tab → Delete) | **R D** | **R** | | | |
| F5 | Choose a donation type for a donation | | | **R** | | |
| F6 | Record a donation (cash, online, in-kind or cheque) | **R** | **C** | **R** | **C** | **C** |
| F7 | View all donations (*Donations* table) | **R** | **R** | **R** | | |
| F8 | View a donation's receipt (*View receipt*) | | | | **R** | |
| F9 | Create a donor's yearly tax statement (*Donors* tab → Tax statement) | **R** | **R** | **R** | | |
| **Total** | | **C R U D** | **C R** | **R** | **C R** | **C** |

Notes on the cells:

- **F3, F4 — Donor R:** the donor is read first, so editing or deleting an id that no longer exists gives a clear message instead of doing nothing.
- **F4 — Donation R:** before deleting, the donor's donations are counted. A donor with donations **cannot be deleted** ("'Mona Ali' has 2 donation(s) and cannot be deleted"), so receipts and the donation history stay complete. This is the same rule as CR2 for lookup values that are in use.
- **F6 — Receipt C and MessageLog C** are done by **observers**, not by the donation code itself (Observer pattern): `ReceiptObserver` saves the decorated receipt, and `DonorNotificationObserver` sends the thank-you and logs it. MessageLog **C** only happens while "Notify donors on new donation" is ticked. The new donation itself is created by the creator for its method (Factory Method pattern).
- **F7 — Donor R, DonationType R:** each donation row is loaded together with its donor and type (one SQL join).
- **F9 — Donor R, Donation R, DonationType R:** the tax statement is built when it is asked for and is not saved. It reads the donor, their donations of the chosen year, and each donation's type, and keeps only the donations whose type is tax-deductible.

**Payments.** Two more functions use the `payments` table:

| # | Function | Donor | Donation | DonationType | Receipt | MessageLog | Payment |
|---|---|:---:|:---:|:---:|:---:|:---:|:---:|
| F10 | Pay for an online donation by card or mobile wallet (then F6 runs) | **R** | **C** | **R** | **C** | **C** | **C U** |
| F11 | View the payment history (*Payments* tab): card, wallet, cash and cheque | **R** | **R** | **R** | | | **R** |

Cash and cheque payments are read from the donations, so nothing is saved twice. Payment **U** only adds the receipt number or marks a payment as refunded. Payments are never deleted. Code: `PaymentController` → `PaymentService` → `PaymentRepository`. Tests: `PaymentControllerTest`, `PaymentAdaptersTest`.

## 2. Why some cells are empty

| Entity | Missing | Why |
|---|---|---|
| Donation | **U**, **D** | A recorded donation is a financial record with a receipt number that has already been issued to the donor (CR3). Changing or deleting it would make the receipt wrong, so a mistake is corrected by recording a new donation, the same way accounting systems work. |
| DonationType | **C**, **U**, **D** | Donation types are a lookup table, managed in the **Lookup Management** module (its own CRUD, with CR1 and CR2). The Donations module only reads them. |
| Receipt | **U**, **D** | A receipt is created once, when the donation is recorded, and then only read. |
| MessageLog | **R**, **U**, **D** | The message log is read on the **Communication** screen, not in this module, and log entries are never changed. |

## 3. Where each letter happens in the code

Every function goes through the same MVC path: **View → Controller → Service → Repository**.

| # | View (`DonationsPanel`) | Controller (`DonationController`) | Service (`DonationService`) | Repository (SQL) |
|---|---|---|---|---|
| F1 | *Add* button | `saveDonor(null, ...)` | `registerDonor(...)` | `DonorRepository.insert` → `INSERT INTO donors` |
| F2 | `refresh()` | `listDonors()` | `findAllDonors()` | `DonorRepository.findAll` → `SELECT ... FROM donors` |
| F3 | *Update* button | `saveDonor(id, ...)` | `updateDonor(...)` | `DonorRepository.findById`, `update` → `UPDATE donors` |
| F4 | *Delete* button (asks "Delete donor ...?") | `deleteDonor(id)` | `deleteDonor(id)` | `DonorRepository.findById`, `countDonations` → `SELECT COUNT(*) FROM donations`, `delete` → `DELETE FROM donors` |
| F5 | `refresh()` | `LookupController.listDonationTypes()` | `LookupService.findAll()` | `DonationTypeRepository.findAll` |
| F6 | *Record donation* button | `recordDonation(...)` | `recordDonation(...)` → creator `orderDonation(...)` → `notifyObservers(...)` | `DonorRepository.findById`, `DonationTypeRepository.findById`, `DonationRepository.insert`; observers: `ReceiptRepository.save`, `MessageLogRepository.save` |
| F7 | `refresh()` | `listDonations()` | `findAllDonations()` | `DonationRepository.findAll` → `SELECT ... JOIN donors JOIN donation_types` |
| F8 | *View receipt* button | `getReceipt(id)` | — | `ReceiptRepository.findByDonationId` → `SELECT content FROM receipts` |
| F9 | *Tax statement* button (asks for the year) | `getTaxStatement(donorId, year)` | `buildTaxStatement(donorId, year)` | `DonorRepository.findById`, `DonationRepository.findAll`; the service keeps the donor's tax-deductible donations of that year |

## 4. Tests that cover the matrix

| Letters | Test |
|---|---|
| Donor **C R U D**, delete blocked while in use | `DonorRepositoryTest`, `DonationServiceTest` (update / delete section), `DonationControllerTest` (`saveDonor...`, `deleteDonor...`) |
| Donation **C R** for all four methods | `DonationServiceTest`, `DonationRepositoryTest` (including a cheque saved and loaded back), `DonationControllerTest` |
| Receipt **C R** | `ReceiptObserverTest`, `ReceiptRepositoryTest`, `DonationControllerTest` (receipt with and without tax information) |
| MessageLog **C** | `DonorNotificationObserverTest` |
| F9 tax statement (Donor, Donation, DonationType **R**) | `TaxStatementTest`, `DonationServiceTest` (tax statements section), `DonationControllerTest` |

---

## 5. Phase 2 tables

Phase 2 added three tables (`users`, `distributions`, `volunteer_hours`) and new columns on `events` (`status`) and `attendees` (`ticket_number`, `attended`). The matrices below cover the functions that use them.

### 5.1 Login and Users

Only an Admin can use P3 to P6. `UserManagementProxy` checks this before every call (Proxy pattern).

| # | Function | User |
|---|---|:---:|
| P1 | First start: create the demo Admin if there are no users | **C R** |
| P2 | Log in | **R** |
| P3 | View the users (*Users* table) | **R** |
| P4 | Add a user | **C R** |
| P5 | Change a role, activate or deactivate | **R U** |
| P6 | Reset a password | **R U** |
| **Total** | | **C R U** |

- **P4, P5 — R:** the username is checked first because it must be unique, and the active Admins are counted because the last one can't be deactivated or made Staff.
- **No D:** users are deactivated, not deleted, so they can be activated again later.

### 5.2 Distributions

| # | Function (*Beneficiaries* screen) | Distribution | Beneficiary |
|---|---|:---:|:---:|
| P7 | View the distributions | **R** | **R** |
| P8 | Record a distribution | **C** | **R** |
| P9 | Remove a distribution | **D** | |
| P10 | Undo or redo the last change | **C** or **D** | **R** |
| P11 | Delete a beneficiary | **R** | **R D** |
| **Total** | | **C R D** | **R D** |

- **P10:** undoing a recording deletes the row, and undoing a removal puts the same row back with its old id (Command pattern). Beneficiary is only read when a row is put back.
- **P11 — Distribution R:** a beneficiary with distributions can't be deleted.
- **No U:** a wrong distribution is undone or removed, then recorded again.
- Beneficiaries are also added and edited on their own tab. That was built in Phase 1 and is not repeated here.

### 5.3 Volunteer hours

| # | Function (*Volunteers* screen) | VolunteerHours | Volunteer | Event |
|---|---|:---:|:---:|:---:|
| P12 | Log hours | **C** | **R** | **R** |
| P13 | View a volunteer's hours and total | **R** | **R** | **R** |
| P14 | View a certificate | **R** | **R** | **R** |
| P15 | Delete a volunteer | **D** | **R D** | |
| **Total** | | **C R D** | **R D** | **R** |

- **P12 — Event R:** only when an event is chosen, because the event is optional.
- **P14:** the certificate is built when it is asked for and is not saved (Template Method pattern).
- **P15 — VolunteerHours D:** the database deletes the hours together with the volunteer (`ON DELETE CASCADE`).

### 5.4 Event stages, tickets and attendance

Each function that changes an event first reads its saved stage, and the stage decides if the action is allowed (State pattern).

| # | Function | Event | Attendee | EventVolunteer | Volunteer | VolunteerHours | MessageLog |
|---|---|:---:|:---:|:---:|:---:|:---:|:---:|
| P16 | Add an event (starts as Planned) | **C** | | | | | |
| P17 | View events, with their attendees and volunteers | **R** | **R** | **R** | **R** | | |
| P18 | Edit an event | **R U** | **R** | | | | **C** |
| P19 | Move an event to its next stage, or cancel it | **R U** | **R** | | | | **C** |
| P20 | Register an attendee and give them a ticket | **R** | **C** | | | | |
| P21 | Mark attendance | **R** | **U** | | | | |
| P22 | Assign a volunteer to an event | **R** | | **C R** | **R** | | |
| P23 | Delete an event | **R D** | **D** | **D** | | **U** | |
| P24 | Send an event reminder (*Communication* screen) | **R** | **R** | | | | **C** |
| **Total** | | **C R U D** | **C R U D** | **C R D** | **R** | **U** | **C** |

- **P18, P19 — Attendee R and MessageLog C:** only when the date or location changes, or the event is cancelled. An observer reads the attendees and sends the messages.
- **P22:** Completed and Cancelled events are refused.
- **P23:** only Planned and Open events can be deleted. The database deletes the attendees and assignments with the event. Logged hours are kept and only lose their link to the event (`ON DELETE SET NULL`).

### 5.5 Impact report

| # | Function (*Reports* screen, Admin only) | Donation | DonationType | Event | Attendee | Distribution | VolunteerHours |
|---|---|:---:|:---:|:---:|:---:|:---:|:---:|
| P25 | Build the report for a year | **R** | **R** | **R** | **R** | **R** | **R** |

The report only reads. `ImpactReportFacade` collects the figures from four repositories, and nothing is saved (Facade pattern).

### 5.6 Where each letter happens in the code

| # | Controller | Service or pattern class | Repository |
|---|---|---|---|
| P1 | — (`Main`, at start) | `UserService.createDemoAdminIfNoUsers` | `UserRepository.count`, `findByUsername`, `insert` |
| P2 | `LoginController` | `AuthenticationService.authenticate` | `UserRepository.findByUsername`, `findPasswordHash` |
| P3 | `UserController.listUsers` | `UserManagementProxy` → `UserService` | `UserRepository.findAll` |
| P4 | `UserController.addUser` | `UserManagementProxy` → `UserService` | `UserRepository.findByUsername`, `insert` |
| P5 | `UserController.changeRole`, `setActive` | `UserManagementProxy` → `UserService` | `UserRepository.findById`, `countActiveAdmins`, `update` |
| P6 | `UserController.resetPassword` | `UserManagementProxy` → `UserService` | `UserRepository.findById`, `updatePasswordHash` |
| P7 | `DistributionController.listDistributions`, `BeneficiaryController.listBeneficiaries` | `DistributionService.listDistributions` | `DistributionRepository.findAll`, `BeneficiaryRepository.findAll` |
| P8 | `DistributionController.recordDistribution` | `CommandHistory` → `RecordDistributionCommand` → `DistributionService.record` | `BeneficiaryRepository.exists`, `DistributionRepository.insert` |
| P9 | `DistributionController.removeDistribution` | `CommandHistory` → `RemoveDistributionCommand` → `DistributionService.remove` | `DistributionRepository.delete` |
| P10 | `DistributionController.undo`, `redo` | `CommandHistory.undo`, `redo` → the command | `DistributionRepository.insert` or `delete` |
| P11 | `BeneficiaryController.deleteBeneficiary` | — | `BeneficiaryRepository.delete` |
| P12 | `VolunteerController.logHours` | `VolunteerService.logHours` | `VolunteerRepository.findById`, `EventRepository.findById`, `VolunteerHoursRepository.insert` |
| P13 | `VolunteerController.listHours`, `totalHours` | `VolunteerService.listHours`, `totalHours` | `VolunteerHoursRepository.findByVolunteer`, `totalHours` |
| P14 | `VolunteerController.getCertificate` | `VolunteerService.buildCertificate` → `VolunteerCertificate` | `VolunteerRepository.findById`, `VolunteerHoursRepository.totalHours`, `findEventNames` |
| P15 | `VolunteerController.deleteVolunteer` | — | `VolunteerRepository.delete` |
| P16, P18 | `EventController.saveEvent` | `EventService.addEvent`, `updateEvent` | `EventRepository.insert`, `update` |
| P17 | `EventController.listEvents`, `listAttendees`, `listVolunteers` | — | `EventRepository.findAll`, `findAttendees`, `VolunteerRepository.findByEvent` |
| P19 | `EventController.changeStage` | `EventService.changeStage` → `EventLifecycle` | `EventRepository.changeStatus` |
| P20 | `EventController.registerAttendee` | `EventService.registerAttendee` → `EventLifecycle` | `EventRepository.addAttendee` |
| P21 | `EventController.markAttendance` | `EventService.markAttendance` → `EventLifecycle` | `EventRepository.markAttendance` |
| P22 | `VolunteerController.assignToEvent` | `VolunteerService.assignToEvent` → `EventLifecycle` | `VolunteerRepository.findByEvent`, `assignToEvent` |
| P23 | `EventController.deleteEvent` | `EventService.deleteEvent` → `EventLifecycle` | `EventRepository.delete` |
| P24 | `CommunicationController.sendReminder` | `ReminderService.sendReminder` → `CommunicationService` | `EventRepository.findById`, `findAttendees`, `MessageLogRepository.save` |
| P25 | `ReportController.buildReport` | `ImpactReportFacade.buildReport` | the `...InYear` methods of the donation, event, distribution and volunteer-hours repositories |

### 5.7 Tests that cover Phase 2

| Tables | Test |
|---|---|
| User | `UserRepositoryTest`, `UserServiceTest`, `AuthenticationServiceTest`, `UserManagementProxyTest`, `UserControllerTest` |
| Distribution | `DistributionControllerTest` |
| VolunteerHours | `VolunteerServiceTest`, `VolunteerControllerTest` |
| Event, Attendee, EventVolunteer | `EventLifecycleTest`, `EventServiceTest`, `EventControllerTest`, `EventsPanelTest`, `VolunteerControllerTest` |
| MessageLog (event messages) | `AttendeeNotificationObserverTest`, `ReminderServiceTest` |
| Impact report | `ImpactReportFacadeTest`, `ReportControllerTest` |
