# Smart Clinic Visit Tracker+  (JAVA-P002 · Programming in Java 25CSE0202)

Desktop application for the front desk of a small multi-doctor clinic, built from the *Technical Planner & Build Blueprint*:
patient registration, appointment booking with a slot grid, tokens and a fair priority queue, consultations with history,
reports, billing, roles, CSV import/export, backups, and a multithreaded simulation. Core Java 17, JDBC, Swing.

## Quick start

**With Maven (recommended)**
```
mvn clean package            # compiles, runs the JUnit tests, builds target/smart-clinic-visit-tracker-1.0.0.jar
java -jar target/smart-clinic-visit-tracker-1.0.0.jar
# or:  mvn exec:java -Dexec.mainClass=clinic.Main
```
**Without Maven** (lab machines): put the optional jars from `lib/README.txt` in `lib/`, then `./build.sh && ./run.sh`
(Windows: `build.bat` then `run.bat`). With *no* jars at all it still runs, using in-memory demo data and the system look and feel.

**Log in** (demo data is created automatically on first run):

| User | Password | Role |
|---|---|---|
| `admin` | `admin123` (you must change it at first login) | Admin – everything |
| `priya` | `priya123` | Receptionist – patients, booking, queue, limited history, reports |
| `mehta` | `mehta123` | Doctor (Dr. Mehta) – own queue, consultation, history, own stats |

## Storage
`config.properties → storage=jdbc` uses the database in `db.url`. Default is a zero-setup **SQLite** file (`clinic.db`).
For **MySQL 8** uncomment the MySQL URL (the database is created on first connect); `sql/schema.sql` / `sql/schema_sqlite.sql` /
`sql/seed.sql` are provided for manual setup. **If the database cannot be opened the app falls back to in-memory storage**
(shown in the status bar as "in-memory (not saved)") so the demo never dies. `storage=memory` forces that mode.

## What is where
```
src/main/java/clinic/
  Main, AppContext          bootstrap + constructor-injection wiring, shutdown
  model/                    Person→Patient/Doctor, Appointment, Visit, User, enums (Priority, AppointmentStatus.canMoveTo, Role…)
  exception/                ClinicException hierarchy (checked) – DataAccessException wraps SQLException
  repository/               Repository<T,ID>, InMemoryRepository<T extends Identifiable<ID>,ID>
  dao/                      Db (DriverManager + lambda helpers + transactions), Jdbc*Dao, Mem*Dao
  service/                  PatientService, SchedulerService+SlotGrid, FrontDeskService, QueueManager, TokenGenerator,
                            ConsultationService, BillingService, ReportService, AuthService, AuditService, Seeder
  concurrent/               ArrivalBuffer<T> (wait/notifyAll), Simulation, ReminderThread, AutoSaveThread, ThreadMonitor
  io/                       AppConfig, FileLogger, PatientCsvService, BackupService, ReportWriter
  util/                     Validator<T>, Validators, FeePolicy, Result<T>, GenericUtil, TextUtil, TimeUtil
  controller/               Patient/Appointment/Queue/Consultation/Report controllers (view → controller → service)
  ui/                       Swing screens (see below)
src/test/java/clinic/       JUnit 5 tests (T01–T20 + extras) – see docs/TEST_REPORT.md
```

### Screens
Login · Dashboard (KPI cards, bar charts, notifications) · Patients (live filter, sort, recent list) · Appointments (slot grid,
book/reschedule/cancel/no-show) · Queue Desk (colour-coded priority queue, Now Serving, check-in, walk-in, emergency, skip) ·
Consultation · History (Older/Newer via `ListIterator`) · Reports (+TXT/CSV export) · Import/Export/Backup · System Monitor
(live `Thread.getState()`, simulation, log tail) · Administration (doctors, users, fee policies).
Shortcuts: `Ctrl+N` new patient, `F5` refresh, `Alt+C` call next.

### Demo script (≈8 min, from the blueprint)
1. Log in as `priya` → role-based menu. 2. Patients → New → bad phone `12345` (field highlighted) → fix it.
3. Appointments → pick a green slot → Book; try booking the same slot again → conflict with suggested alternatives.
4. Queue Desk → Walk-in, Check in appointment, **Emergency walk-in** → emergency is served first; token slip shown.
5. Log in as `mehta` → Call Next → Consultation → Complete Visit (receipt) → History → Older/Newer.
6. As `admin` → System Monitor → **Start simulation**: watch thread states (WAITING / TIMED_WAITING / BLOCKED), buffer fill, queue and dashboard move.
7. Import/Export → import `sql/sample_import.csv` → 3 imported, 2 rejected with reasons (`rejects.csv`). 8. Reports → Generate → Export TXT.

## Design decisions / deviations from the blueprint (so you can explain them in the viva)
* **Aging stops at SENIOR.** `EMERGENCY` is reserved for staff triage, otherwise a long-waiting senior would be billed the emergency surcharge. Aging data (`agedAt`) is separate from `checkInTime`, so promotions never distort waiting-time reports.
* **Cancelled appointments set `slot_start = NULL`** so `UNIQUE(doctor_id, slot_start)` frees the slot for rebooking.
* **Simulation uses a reception consumer + one `DoctorWorker` per doctor** (instead of doctors consuming the shared buffer) because an arrival is tied to a doctor's own queue; doctors sleep in `wait()` until their queue has someone (`QueueManager.awaitNext`).
* Listeners are fired **after** the queue lock is released; database writes never happen inside the QueueManager monitor.
* `users` has extra `doctor_id`, `must_change`; `doctors` has `active`; `appointments` has `reason`; `audit_log.at` is `logged_at`.
* `queue.enforceShift=false` by default so the demo works at any hour of the day.
* FlatLaf is applied by reflection (app runs without the jar); the date picker is a built-in `JSpinner`, charts are custom `Graphics2D` – no extra libraries needed.
* Per-patient visit history is loaded on demand (fine for a small clinic; a large deployment would page it).

## Verification status (honest)
* ✅ **59 JUnit-style tests pass** against in-memory storage (validation, booking races, reschedule/cancel, state machine, 100-thread tokens, queue order, aging, producer/consumer, simulation + clean shutdown, reports, billing, CSV, backup, auth, generics).
* ✅ Every screen was constructed and painted headlessly under all three roles; screenshots reviewed.
* ✅ All JDBC SQL statements and both schema files were executed against a real SQLite engine (syntax, columns, placeholder counts).
* ⚠️ **Not run here:** the JDBC drivers themselves (no network to download them), the MySQL dialect, the Maven build, and interactive mouse/keyboard use of the GUI (the sandbox JRE is headless). Please run `mvn clean package` once and click through the demo script before your evaluation.

## Troubleshooting
* *"database unavailable … using in-memory demo storage"* → driver jar missing or MySQL not running; fix `db.url`, or ignore for a demo.
* Locked out after 3 wrong passwords → wait 30 s.
* Start fresh → stop the app and delete `clinic.db`, `logs/`, `backups/`, `reports/`.
