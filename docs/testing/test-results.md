# Test Results

| Field | Value |
|---|---|
| Date | 27.12.2026 |
| Test type | Java standard-library harness |
| Runner | `run-tests.ps1` |
| Required JDK | JDK 17 or later |
| Result | 18 passed, 0 failed |

## Test Scenarios

| ID | Scenario | Requirement |
|---|---|---|
| T1-T2 | Time-slot overlap and day separation | HC-02 |
| T3 | Working-hours boundary | HC-04 |
| T4 | Room capacity deficit | HC-05 |
| T5 | Theory/laboratory room type mismatch | HC-06 |
| T6 | Room conflict | HC-02 |
| T7 | Instructor conflict | HC-01 |
| T8 | Year-group conflict | HC-03 |
| T9 | Manual reassignment ignores current session | FR-06 |
| T10 | Fixed-time scheduling | HC-08 |
| T11 | `NO_ROOM` classification | FR-03 |
| T12 | Instructor-preference warning | SC-02 |
| T13 | Year grid, CSV, text, and summary exports | FR-08 |
| T14 | `Fri` is recognized under Turkish language settings | HC-08, NFR-04 |
| T15 | Header lines are skipped under Turkish language settings | FR-02, NFR-04 |
| T16 | Friday unavailability is loaded under Turkish language settings | HC-07, NFR-04 |
| T17 | Unavailable instructor at a fixed time is classified as `CONSTRAINT` | HC-07, FR-03 |
| T18 | Conflict is classified as `CONSTRAINT` although another room is too small | FR-03 |

Run:

```powershell
.\run-tests.ps1
```
