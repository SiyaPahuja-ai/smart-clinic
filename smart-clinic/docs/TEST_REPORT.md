# Test report

Run with `mvn test`. Result of the last run: **59 passed, 0 failed** (in-memory storage; no GUI interaction).

| ID | Area | Test method (src/test/java/clinic) | Result |
|---|---|---|---|
| T01 | Validation | `ValidationAndPatientTest.t01_badPhoneIsRejected`, `t01b_otherFieldsRejected` | PASS |
| T02 | Registration | `t02_duplicatePhoneRejected` | PASS |
| T03 | Scheduling | `SchedulerTest.t03_pastSlotRejected`, `outsideShiftAndOffBoundaryRejected` | PASS |
| T04 | Scheduling | `t04_twoThreadsSameSlotExactlyOneWins` (4 threads → 1 success, 3 conflicts) | PASS |
| T05 | Scheduling | `t05_rescheduleToTakenSlotKeepsOriginal` | PASS |
| T06 | State | `t06_stateMachine`, `QueueAndConsultationTest.t06b_completeOnCancelledIsRefused` | PASS |
| T07 | Tokens | `t07_tokensUniqueUnder100Threads` (+ `raceConditionDemoUnsafeCounterLosesUpdates`) | PASS |
| T08 | Queue | `t08_emergencyJumpsAhead` | PASS |
| T09 | Queue | `t09_equalPriorityKeepsTokenOrder` | PASS |
| T10 | Aging | `t10_agingPromotesLongWaiters`, `agingNeverTouchesEmergencyOrSenior` | PASS |
| T11 | Queue | `t11_callNextOnEmptyQueue` | PASS |
| T12 | Concurrency | `ConcurrencyTest.t12_producerBlocksWhenBufferFullNothingLost` | PASS |
| T13/T14 | JDBC | **Not run** - needs a JDBC driver (no network in the build sandbox). All SQL was executed against SQLite separately; please run these against your DB before the evaluation | NOT RUN |
| T15 | Reports | `ReportBillingTest.t15_fixedDatasetGivesKnownNumbers`, `streamsAndSqlAggregateAgree` | PASS |
| T16 | Reports | `t16_emptyDayIsAllZeros` | PASS |
| T17 | Files | `FileAuthTest.t17_csvImportThreeGoodTwoBad` | PASS |
| T18 | Files | `t18_missingFileGivesFriendlyException` | PASS |
| T19 | Billing | `t19_billingPolicyOrder` | PASS |
| T20 | Generics | `t20_genericsWorkWithBothRepositoriesAndTypes` | PASS |
| extra | Auth, backup, logger, simulation, restart recovery, ListIterator history, daemon shutdown | see test classes | PASS |
