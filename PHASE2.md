# Ripple — Phase 2 Plan

Phase 2 adds **6 design patterns**, **admin pages** and the features the assignment asks for that the app doesn't have yet. The work is split into **6 sections, one per person**. Each section has one pattern, one feature, its screen and its tests.

> **How to use this file:** find your section, follow its steps from top to bottom, tick the boxes as you go, and update the progress table when you finish.

---

## Progress

| Section | Pattern | What it builds | Owner | Reviewer | Status |
|:-:|---|---|---|---|:-:|
| 0 | — | Shared setup | Mireille | Abdallah | Done |
| 1 | Proxy | Login, roles, Users admin page | Abdallah | Mireille | Done |
| 2 | Command | Distributions to beneficiaries, with Undo/Redo | Sandra | Abdallah | Done |
| 3 | Template Method | Volunteer hours and certificates | Nouran | Sandra | Done |
| 4 | State | Event stages, tickets, attendance | Sohila | Nouran | Done |
| 5 | Adapter | WhatsApp channel, event reminders | Habeba | Sohila | Done |
| 6 | Facade | Impact report, Reports admin page | Mireille | Habeba | Done |
| 7 | — | Integration and oral practice | everyone | everyone | In progress |

Status values: Not started, In progress, In review, Done.

---

## How Phase 2 is graded

| Item | Code | Oral (each student) | Section |
|---|:-:|:-:|:-:|
| Command Pattern | 1 | 1 | 2 |
| Adapter Pattern | 1 | 1 | 5 |
| Facade Pattern | 1 | 1 | 6 |
| Template Method Pattern | 1 | 1 | 3 |
| Iterator Pattern | 1 | 1 | **left out** |
| State Pattern | 1 | 1 | 4 |
| Proxy Pattern | 1 | 1 | 1 |
| Admin Pages | 1 | 1 | 1, 6 |
| Core module management | 1 | 1 | 2, 3, 4, 5 |
| All system working | 1 | 1 | 7, everyone |
| **Total** | **10** | **10** | |

**Iterator is left out by team decision.** Unless the instructor agreed to drop it, the most we can get is 9/10 for the code. It can still be asked about in the oral, so everyone should know the idea.

---

## Ground rules

1. **Section 0 is merged before anyone else starts.** It touches the files everyone shares.
2. **One branch and one pull request per section.** Name it `phase2/section-N`. Your reviewer reads it and tries the screen before it's merged.
3. **Keep the MVC layers apart**, same as Phase 1. Screens only call controllers, and only `repository` uses SQL. `ArchitectureRulesTest` checks part of this.
4. **Don't change `Database.java` after Section 0.** If you need another column, tell the group first.
5. **Connect your work in `Main.java`** under the comment `// Phase 2 - Section N`.
6. **Add your classes to [docs/class-diagram.md](docs/class-diagram.md) in the same pull request.** `DiagramConsistencyTest` fails if a class is missing from the complete diagram. Don't regenerate the pictures in `docs/images/`; that happens once in Section 7.
7. **Put a Javadoc on every class.** If it's part of a pattern, name the pattern and its role.
8. **Every button ends with a green or red message** in the status bar.
9. `mvn test` passes before you open the pull request.

### Done means (every section)

- [ ] The feature works from its screen, and the data is still there after a restart.
- [ ] Wrong input shows a clear red message and saves nothing.
- [ ] New tests cover the pattern and the rules, and `mvn test` passes.
- [ ] The class diagram has the new classes, plus a small pattern diagram in section 5 of that file.
- [ ] The README grading table has a row for your pattern.
- [ ] You can explain the pattern without notes.

---

## Section 0 — Shared setup (Mireille)

**In short:** change the shared files once, so the other sections don't clash.

**1. Database** (in `Database.java`)
- [x] Add three tables:

| Table | Columns | Used by |
|---|---|:-:|
| `users` | id, username (unique, ignoring case), password_hash, role, active | 1 |
| `distributions` | id, beneficiary_id, item, quantity, estimated_value, distributed_on, outcome | 2, 6 |
| `volunteer_hours` | id, volunteer_id, event_id (optional), work_date, hours, notes | 3, 6 |

- [x] Foreign keys: deleting a volunteer deletes their hours. Deleting an event keeps the hours and clears `event_id`. A beneficiary with distributions **can't** be deleted.
- [x] Add three columns, both in the `CREATE TABLE` text and with `addColumnIfMissing` for older databases:

| Column | Type | Used by |
|---|---|:-:|
| `events.status` | `TEXT NOT NULL DEFAULT 'OPEN'` | 4 |
| `attendees.ticket_number` | `TEXT` | 4 |
| `attendees.attended` | `INTEGER NOT NULL DEFAULT 0` | 4 |

  The default is `OPEN` so events that already exist keep accepting registrations.

**2. Window and packages**
- [x] Add **Reports** and **Users** to the sidebar in `MainFrame`, with a simple placeholder for each.
- [x] Add the packages `command`, `document`, `state`, `proxy` and `facade`, each with a `package-info.java`.
- [x] Add those packages to `CLUSTERS` and `COLUMNS` in `docs/tools/render_class_diagram.py`.
- [x] Add the `// Phase 2 - Section N` comments to `Main.java`.

**3. Tests**
- [x] Extend `DatabaseTest`: the new tables exist, and an older database gets the new columns without losing data.

---

## Section 1 — Proxy: login, roles and the Users page (Abdallah)

**In short:** people log in as Admin or Staff. A **protection proxy** stands in front of the user management code and refuses anyone who isn't an Admin.

| Role in the pattern | Class |
|---|---|
| Subject (interface) | `UserManagement` |
| Real subject | `UserService` |
| Proxy | `UserManagementProxy` |
| Client | `UserController` |

### Steps
- [x] `User` and `UserRole` (ADMIN, STAFF) in `model`, and `UserRepository`.
- [x] `PasswordHasher`: salted PBKDF2, which is built into Java. Never save or log the plain password.
- [x] `Session` holds the logged-in user. Pass it through constructors; don't make it a Singleton.
- [x] `UserManagement`: list users, add a user, change a role, activate or deactivate, reset a password.
- [x] `UserService` does the real work. Rules: usernames are unique, and the last active Admin can't be deactivated or made Staff.
- [x] `UserManagementProxy` has the same interface. It checks the session, then passes the call on, or refuses and logs the attempt.
- [x] `AuthenticationService` checks the username and password. Deactivated users can't log in.
- [x] `LoginDialog` opens before the main window. Closing it closes the app.
- [x] `UsersPanel` replaces the placeholder.
- [x] Staff don't see **Users** or **Reports** in the sidebar. Hiding a button isn't security, so the proxy still checks every call.
- [x] On first run, create a demo account `admin` / `admin123`. Put it in the README and mark it as **demo only**.

### Tests
- [x] As Admin, the proxy passes the call on. As Staff or logged out, it refuses and `UserService` is never called.
- [x] Wrong password, deactivated user, duplicate username, last Admin.

### Demo
Log in as admin → add a Staff user → log in as them → Users and Reports are gone → show the proxy test where Staff is refused.

---

## Section 2 — Command: distributions with Undo/Redo (Sandra)

**In short:** record what each beneficiary received. Every action is an object that can be undone and redone.

| Role in the pattern | Class |
|---|---|
| Command (interface) | `Command` with `execute()`, `undo()`, `describe()` |
| Concrete commands | `RecordDistributionCommand`, `RemoveDistributionCommand` |
| Invoker | `CommandHistory` |
| Receiver | `DistributionService` |

### Steps
- [x] `Distribution` in `model`, and `DistributionRepository`.
- [x] `DistributionService` rules: the beneficiary exists, the item is filled in, the quantity is above 0, the value isn't negative, and the date isn't in the future.
- [x] The two commands. Each one remembers what it needs to undo itself.
- [x] Undoing a removal puts the row back **with its old id**. Otherwise earlier commands in the history point to a row that no longer exists.
- [x] `CommandHistory` keeps an undo stack and a redo stack. A new command clears the redo stack. A command that fails isn't added.
- [x] `DistributionController`.
- [x] A **Distributions** tab on the Beneficiaries screen: table, form, and **Record / Remove / Undo / Redo** buttons. Undo and Redo are disabled when there's nothing to undo or redo.
- [x] An **outcome** field ("family fed for a month"), which covers the assignment's "monitoring the impact of programs".
- [x] `BeneficiaryController`: deleting a beneficiary who has distributions shows a clear red message, not a database error.

### Tests
- [x] Record → undo → redo, and remove → undo, each leaves the right rows.
- [x] A new command after an undo clears redo.
- [x] Undo with an empty history does nothing bad.

### Demo
Record a distribution → Undo, it disappears → Redo, it's back → Remove it → Undo.

---

## Section 3 — Template Method: volunteer hours and certificates (Nouran)

**In short:** log volunteer hours and print a certificate. Certificates and tax statements share one fixed document skeleton, and each fills in its own parts.

| Role in the pattern | Class |
|---|---|
| Abstract class with the template method | `OrganizationDocument` with `final render()` |
| Concrete classes | `VolunteerCertificate`, `TaxStatement` (already exists) |
| Steps the subclasses write | `title()`, `recipient()`, `body()`, `summary()` |
| Optional hook | `footer()`, empty by default |

### Steps
- [x] `VolunteerHours` in `model`, and `VolunteerHoursRepository`.
- [x] `VolunteerService` rules: hours are above 0 and at most 24 per entry, the date isn't in the future, and the volunteer exists.
- [x] `OrganizationDocument` in the `document` package. `render()` is `final`, so subclasses can't change the order of the steps.
- [x] Make `TaxStatement` extend it. Its text must stay **exactly the same**, so `TaxStatementTest` passes without changes.
- [x] `VolunteerCertificate`: name, total hours, the events they helped at, and a signature line using the `footer()` hook.
- [x] No certificate for a volunteer with 0 hours; show a red message.
- [x] On the Volunteers screen: **Log hours**, a list of that volunteer's hours, and **View certificate**.

### Tests
- [x] The steps always run in the same order, and the footer is missing unless a subclass adds it.
- [x] The certificate total matches the logged hours.
- [x] Invalid hours are rejected.

### Demo
Log 3 + 5 hours → open the certificate, it says 8 → open a tax statement → show that both use the same `render()`.

> `DonationFactory.orderDonation()` already works a bit like a template method. Present `OrganizationDocument` as our Template Method, because that's the one built for it.

---

## Section 4 — State: event stages, tickets and attendance (Sohila)

**In short:** an event moves through stages, and what you can do depends on its stage. Each stage is a class, so there are no long `if`/`switch` chains.

| Role in the pattern | Class |
|---|---|
| State (interface) | `EventState` |
| Concrete states | `PlannedState`, `OpenState`, `OngoingState`, `CompletedState`, `CancelledState` |
| Context | `EventLifecycle`, which holds an event's current state |

| Stage | Next stages | Register / ticket | Mark attendance | Assign volunteers | Edit details |
|---|---|:-:|:-:|:-:|:-:|
| Planned | Open, Cancelled | no | no | yes | yes |
| Open | Ongoing, Cancelled | **yes** | no | yes | yes |
| Ongoing | Completed | no | **yes** | yes | no |
| Completed | none | no | no | no | no |
| Cancelled | none | no | no | no | no |

### Steps
- [x] `EventStatus` in `model`, with one value per stage. This is what's saved in `events.status`.
- [x] The state classes. An action that isn't allowed throws a `ValidationException` with a clear reason.
- [x] New events are saved as **Planned**. Write the status explicitly, because the column's default is `OPEN`.
- [x] Editing an event must **keep its stage**. `EventController.saveEvent` builds a new `Event` from the form, so this is easy to break.
- [x] Registering gives the attendee a ticket number like `TKT-0003-0012` (event id, attendee id).
- [x] Mark an attendee as attended.
- [x] Cancelling an event notifies its attendees through the existing `EventService` observers.
- [x] On the Events screen: a Stage column, buttons to move to the next stage, ticket numbers, and an attendance checkbox. Disable buttons the stage doesn't allow.
- [x] Update existing tests that register attendees, since a new event now has to be opened first.

### Tests
- [x] Every allowed move works and every other move is refused.
- [x] Registration only in Open, attendance only in Ongoing, volunteers assigned in any stage except Completed and Cancelled.
- [x] The stage survives an edit and a reload.

### Demo
Create an event → registering is refused → Open it → register, ticket appears → Start it → mark attendance → Complete it → nothing can be changed.

---

## Section 5 — Adapter: WhatsApp and event reminders (Habeba)

**In short:** plug in an outside WhatsApp service whose methods don't match ours, without changing that service or `CommunicationService`. Then use the channels to remind attendees about an event.

| Role in the pattern | Class |
|---|---|
| Target (interface) | `CommunicationStrategy` (already exists) |
| Adaptee | `WhatsAppGateway`, a simulated outside service |
| Adapter | `WhatsAppAdapter` |
| Client | `CommunicationService` (no changes) |

### Steps
- [x] `WhatsAppGateway` must look like someone else's code. Example: `int pushText(String internationalNumber, String text)`, where `0` means sent and other numbers are errors. It has no subject and knows nothing about our classes.
- [x] `WhatsAppAdapter` does the translation:
  - local phone number → international format (`010...` → `+2010...`)
  - subject + body → one text
  - number code → `DeliveryResult`
- [x] Add `WHATSAPP` to `ContactChannel`, and add the adapter to the strategies map in `Main.java`.
- [x] Donors who prefer WhatsApp need a valid phone number (the donor checks in `DonationService`).
- [x] Check the hints and limits on the Communication screen for the new channel.
- [x] `ReminderService` and a **Send reminder** button on the Communication screen: choose an event, and every attendee gets its name, date and location. Refuse past events and events with no attendees.
- [x] Give `ReminderService` its own `CommunicationService` object, like the attendee observer has, so it doesn't change the channel chosen on the screen.
- [x] After Section 4 is merged, also refuse Completed and Cancelled events.
- [x] Sending stays **simulated**, and the screen says so.

### Tests
- [x] Number format, joined text, and each gateway code → the right result.
- [x] A donor who prefers WhatsApp gets their thank-you on WhatsApp.
- [x] Reminder for a future event, a past event, and an event with no attendees.

### Demo
Send a WhatsApp message to donors → see it in the message log → send an event reminder → show that `CommunicationService` didn't change.

---

## Section 6 — Facade: impact report and the Reports page (Mireille)

**In short:** an admin presses one button and gets a yearly report. Behind it, one class talks to all the modules, so the screen doesn't have to.

| Role in the pattern | Class |
|---|---|
| Facade | `ImpactReportFacade` with `buildReport(int year)` |
| Subsystems | the donation, volunteer, event and beneficiary repositories |
| Result | `ImpactReport` |
| Client | `ReportController` |

### Steps
- [x] **Start with data that already exists:** donation count and total value, donation value per type, and number of events that year.
- [x] **After Section 2 is merged:** number of distributions, their value, and how many beneficiaries were helped.
- [x] **After Section 3 is merged:** total volunteer hours.
- [x] **After Section 4 is merged:** completed events and attendance rate. Show 0% when nobody registered, with no division by zero.
- [x] `ReportController` only lets Admins build a report, using the `Session` from Section 1.
- [x] `ReportsPanel` replaces the placeholder: choose a year, see the numbers, and see the latest activity from the logger.
- [x] The facade only collects and combines. Business rules stay in the services.

### Tests
- [x] A year with known data gives the right numbers, and data from other years isn't counted.
- [x] An empty year gives zeros.
- [x] Staff are refused.

### Demo
Open Reports → build this year's report → add a donation and a distribution → build it again and the numbers change → show that the controller makes one call.

---

## Section 7 — Integration and oral practice (everyone)

### Who does what

| Person | Job | Status |
|---|---|---|
| Abdallah | Run the whole app as Staff and list anything that breaks | Done |
| Sandra | Update [docs/crud-matrix.md](docs/crud-matrix.md) with the new tables | Done |
| Nouran | Update [docs/architecture.md](docs/architecture.md): packages, data model, and replace section 8 | Done |
| Sohila | Run the whole app as Admin from an empty database and list anything that breaks | Done |
| Habeba | Finish the README: Phase 2 intro, grading table, new screenshot | Done |
| Mireille | Regenerate the class diagram pictures, and check that `mvn package` builds a working `ripple.jar` | Done |

Each bug is fixed by the owner of that section.

### Final checks
- [x] All 6 sections are merged and `mvn test` passes on `main`.
- [x] The app starts with **no** database, and also with a Phase 1 database, keeping its data.
- [ ] `java -jar target/ripple.jar` works on a computer that didn't build it.
- [x] No placeholder screens are left.

### Oral practice
Every student is graded on **every** item, so each owner teaches their pattern to the group. Everyone should be able to open the code for all six and answer these:

| Question | Short answer |
|---|---|
| Proxy or Decorator? | Both wrap an object with the same interface. Proxy **controls access**; Decorator **adds behavior**. |
| State or Strategy? | Same shape. With Strategy, the client picks the algorithm. With State, behavior changes as the object moves between stages. |
| Adapter or Facade? | Adapter **changes an interface** to one we already expect. Facade **gives a simpler interface** to many classes. |
| Template Method or Strategy? | Template Method changes steps by **inheritance**. Strategy swaps the whole algorithm by **composition**. |
| Template Method or Factory Method? | Template Method fixes the order of steps. Factory Method is about which object gets **created**, and is often one step inside a template. |
| Why Command, not just a method call? | The action becomes an object, so we can store it, undo it and redo it. |
| What is Iterator? | It goes through a collection one item at a time without showing how the collection is stored. Java's `for (x : list)` uses it. We didn't write our own. |

- [ ] Each person has taught their pattern to the group.
- [ ] Each person has demoed a section that **isn't** theirs.

---

## Not in Phase 2

- The Iterator pattern
- Real email, SMS, WhatsApp or social media sending
- Online payments
- Web or mobile versions
