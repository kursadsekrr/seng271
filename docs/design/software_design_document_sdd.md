# Timetable Management System

**Software Design Document (SDD)**

| Field | Value |
|---|---|
| Version | 2.0 |
| Date | 27.12.2026 |
| Replaces | Version 1.0, dated 10.11.2026 |
| Related SRS | Version 2.0, dated 27.12.2026 |
| Course | SENG 271, Fall 2026/2027 |
| Team | Team 01 |
| Members | Orhan Yalın Öztürk (yalinozturk), Kürşad Şeker (kursadsekrr) |
| Repository | <https://github.com/kursadsekrr/seng271> |

## Revision History

| Version | Date | Authors | Summary |
|---|---|---|---|
| 1.0 | 10.11.2026 | Orhan Yalın Öztürk, Kürşad Şeker | Initial design, based on SRS 1.0. |
| 2.0 | 27.12.2026 | Orhan Yalın Öztürk, Kürşad Şeker | Updated to match the implemented classes, algorithm, and tests. Section 10 lists the changes. |

## 1. Introduction

This document describes the design of the Department Course Timetable Management System, a standalone Java SE 17 console application. It explains how the submitted code is organized, how the scheduling algorithm works, and where each requirement of SRS 2.0 is implemented.

Requirement IDs (FR, NFR), constraint IDs (HC, SC), and deviation IDs (D-01 to D-07) are defined in the SRS.

## 2. System Overview

The code is divided into packages by responsibility. All data is held in memory while the application runs.

| Part | Package | Classes | Responsibility |
|---|---|---|---|
| Entry point | (default) | `Main` | Creates `ConsoleUI` and starts the menu. |
| User interface | `ui` | `ConsoleUI` | Shows the menu, reads user input, and calls the other parts. |
| Input and output | `io` | `FileParser`, `Exporter` | Reads and validates the input files; draws the year grid and writes the timetable files. |
| Domain model | `model` | `Course`, `Session`, `Instructor`, `Room`, `TimeSlot`, `Assignment`, `Timetable`, `SpecialConstraint`, `UnscheduledReason`; enums `SessionType`, `RoomType`, `DayOfWeekEnum` | Represents the department data and the current timetable. |
| Scheduling | `scheduler` | `Scheduler`, `ConstraintChecker` | Places sessions and checks hard and soft constraints. |
| Classroom request | `service` | `EmailDraftService` | Writes the request letter to the Student Affairs Office. |

## 3. UML Class Diagram

The diagram is split into two parts so that it stays readable on A4. `Timetable` appears in both and connects them. Simple getters, constructors, and enums are omitted. The diagram source is Mermaid text in `docs/design/software_design_document_sdd.md`.

**Application classes**

```mermaid
classDiagram
  direction LR
  class ConsoleUI {
    +start() void
  }
  class FileParser {
    +parseCourses(File) List~Course~
    +parseInstructors(File) List~Instructor~
    +parseRooms(File) List~Room~
    +parseConstraints(File, Set) List~SpecialConstraint~
  }
  class Scheduler {
    +generateTimetable(...) void
  }
  class ConstraintChecker {
    +validateHardConstraints(...) String
    +checkSoftConstraints(...) List~String~
  }
  class Exporter {
    +exportYearTimetable(...) void
    +exportCompleteTimetable(...) void
    +exportSummary(...) void
  }
  class EmailDraftService {
    +generateClassroomRequestDraft(...) String
    +saveDraftToFile(...) void
  }
  class Timetable {
    +addAssignment(Assignment) void
    +removeAssignment(String) Assignment
  }
  ConsoleUI --> FileParser
  ConsoleUI --> Scheduler
  ConsoleUI ..> Exporter
  ConsoleUI --> EmailDraftService
  ConsoleUI --> "1" Timetable
  Scheduler --> "1" ConstraintChecker
  Scheduler ..> Timetable
  ConstraintChecker ..> Timetable
  Exporter ..> Timetable
```

**Domain model**

```mermaid
classDiagram
  direction TB
  class Timetable {
    +addAssignment(Assignment) void
    +removeAssignment(String) Assignment
    +getAssignmentsForYear(int) List~Assignment~
  }
  class UnscheduledReason {
    -ProblemType problemType
    -String details
  }
  class Assignment
  class Session {
    -String sessionId
    -SessionType sessionType
    -int durationHours
    -int studentCount
    -int yearGroup
  }
  class TimeSlot {
    -DayOfWeekEnum day
    -int startHour
    -int duration
    +overlapsWith(TimeSlot) boolean
  }
  class Room {
    -String roomId
    -int capacity
    -RoomType roomType
    +isAvailableAt(TimeSlot) boolean
  }
  class Course {
    -String courseCode
    -int theoryHours
    -int labHours
    +createSessions(Instructor) List~Session~
  }
  class Instructor {
    -String instructorId
    -String fullName
    +isAvailableAt(TimeSlot) boolean
  }
  class SpecialConstraint {
    -String courseCode
    -String constraintType
    -String value
    +isMandatory() boolean
  }
  Timetable o-- "0..*" Assignment
  Timetable o-- "0..*" UnscheduledReason
  UnscheduledReason --> "1" Session
  Assignment --> "1" Session
  Assignment --> "1" TimeSlot
  Assignment --> "1" Room
  Course ..> Session : creates
  SpecialConstraint ..> Course : refers to by code
  Session --> "0..1" Instructor
  Instructor --> "0..*" TimeSlot : unavailable
  Room --> "0..*" TimeSlot : unavailable
```

## 4. Class Descriptions

| Class | Responsibility | Key attributes | Key methods |
|---|---|---|---|
| `ConsoleUI` | Runs the menu loop and one handler per menu option. | `scanner`, `fileParser`, `scheduler`, `emailService`, `timetable`, lists of loaded data | `start()` |
| `FileParser` | Reads the four input files and collects parsing warnings. | `parsingWarnings: List<String>` | `parseCourses()`, `parseInstructors()`, `parseRooms()`, `parseConstraints()`, `getParsingWarnings()` |
| `Exporter` | Draws the weekly grid and writes text and CSV files. All methods are static. | None | `renderYearGrid()`, `exportYearTimetable()`, `exportCompleteTimetable()`, `exportSummary()` |
| `Course` | Holds one course and splits it into sessions. | `courseCode`, `yearGroup`, `instructorId`, `theoryHours`, `labHours`, `studentCount` | `createSessions()` |
| `Session` | One indivisible theory or laboratory block. | `sessionId`, `sessionType`, `durationHours`, `studentCount`, `instructor`, `yearGroup` | Getters |
| `Instructor` | Holds an instructor's unavailable hours and preference. | `instructorId`, `fullName`, `unavailableSlots`, `preferredTimePreference` | `isAvailableAt()`, `addUnavailableSlot()` |
| `Room` | Holds a room's capacity, type, and unavailable hours. | `roomId`, `building`, `capacity`, `roomType`, `unavailableSlots` | `isAvailableAt()`, `addUnavailableSlot()` |
| `TimeSlot` | An immutable day, start hour, and duration. | `day`, `startHour`, `duration` | `overlapsWith()`, `isWithinWorkingHours()`, `getEndHour()` |
| `SpecialConstraint` | One line of `constraints.txt`. | `courseCode`, `constraintType`, `value`, `isMandatory` | `isMandatory()` |
| `Assignment` | Connects a session to a time slot and a room. | `session`, `timeSlot`, `room` | Getters |
| `Timetable` | Holds the assignments, unscheduled sessions, and warnings. | `sessionAssignments`, `unscheduledSessions`, `warnings` | `addAssignment()`, `removeAssignment()`, `getAssignment()`, `getAssignmentsForYear()`, `clear()` |
| `UnscheduledReason` | Records why a session was not placed. | `session`, `problemType`, `details` | Getters |
| `Scheduler` | Runs the two-phase scheduling algorithm. | `constraintChecker` | `generateTimetable()`, `getConstraintChecker()` |
| `ConstraintChecker` | Checks one session, slot, and room combination. | None | `validateHardConstraints()`, `checkSoftConstraints()` |
| `EmailDraftService` | Suggests a free time and writes the request letter. | None | `generateClassroomRequestDraft()`, `saveDraftToFile()` |

## 5. Design Decisions

| Question | Decision | Reason |
|---|---|---|
| How is a course split into sessions? | `Course.createSessions()` creates one `Session` of type `THEORY` and one of type `LABORATORY`. A block with zero hours is not created. | The two types differ only in room type and code, so an enum is enough and subclasses are not needed. |
| How is a time slot represented? | An immutable `TimeSlot` with a `DayOfWeekEnum`, a start hour, and a duration in hours. | A block is always consecutive, and overlap is one comparison. |
| How is the timetable stored? | One `LinkedHashMap` in `Timetable`, from session ID to `Assignment`. Year views are filtered from it. | There is a single source of truth, and the order of placement is kept in lists and exports. |
| How is availability stored? | `Instructor` and `Room` each keep an `ArrayList` of unavailable `TimeSlot` objects. | The same overlap method is used for availability and for conflicts. |
| How are special requests represented? | `SpecialConstraint` stores the course code, type, value, and a mandatory flag. | New request types can be read without changing the file format. The scheduler does not yet use the flag (D-01). |
| How are hard constraints checked? | One method, `ConstraintChecker.validateHardConstraints()`, checks the rules in a fixed order. It returns `null` if all pass, or a message starting with the constraint code. | Generation and manual modification share the same rules, and the user sees which rule failed. |
| How are input errors handled? | `FileParser` skips an invalid line, records a warning with the line number, and continues. | One bad line does not prevent the use of the other data. Exceptions are listed as D-03 and D-04. |
| Which collections are used? | `ArrayList` for loaded data and sessions, `HashMap` for lookup by ID or course code, `HashSet` for valid course codes, `LinkedHashMap` for assignments. | Lists keep file order, which makes the result deterministic; maps give direct lookup. |
| How is text compared? | Upper- and lower-case conversion uses `Locale.ROOT`. | Results do not depend on the computer's language. Under Turkish settings the default conversion turns `Fri` into `FRİ`. |

## 6. Automatic Scheduling Algorithm

### 6.1 Strategy

The algorithm is a deterministic two-phase greedy heuristic.

1. **Order of sessions.** Phase 1 places sessions with a fixed-time request, in file order. Phase 2 places the others: theory before laboratory, then longer sessions first, then larger enrollment first.
2. **Candidate time slots.** A fixed-time session has only its requested slot. For other sessions the search goes from Monday to Friday and, within each day, from 09:00 to the last start hour that ends by 17:00.
3. **Candidate rooms.** Rooms are tried in the order of `rooms.csv`. If the course has a specific-room request, only that room is tried.
4. **Constraint check.** Each combination is passed to `ConstraintChecker.validateHardConstraints()`. In Phase 2, rooms of the wrong type or with too few seats are skipped first.
5. **Conflicts.** After a failed check, the next room is tried in the same slot, then the next hour, then the next day. Earlier assignments are never moved.
6. **Acceptance.** The first valid combination is recorded. `ConstraintChecker.checkSoftConstraints()` then adds any warnings.
7. **Failure.** When no combination is left, the session is recorded as unscheduled. The type is `NO_ROOM` if no candidate room was suitable and at least one was rejected for capacity (or, in Phase 1, for type). Otherwise it is `CONSTRAINT`.

### 6.2 Flowchart

```mermaid
flowchart TB
  A(["Start"]) --> B["Clear timetable and expand courses into sessions"]
  B --> C["Separate fixed-time and flexible sessions; sort flexible sessions"]
  C --> D{"Session left?<br/>Fixed first, then flexible"}
  D -- No --> Z["Show totals, unscheduled sessions, and warnings"] --> E(["End"])
  D -- Yes --> F["Take next session and its first candidate slot and room"]
  F --> G{"All hard constraints satisfied?"}
  G -- Yes --> H["Record assignment"] --> I["Log soft-constraint warnings, if any"] --> D
  G -- No --> J{"Another room, hour, or day to try?"}
  J -- Yes --> K["Take next candidate"] --> G
  J -- No --> L["Record as unscheduled: NO_ROOM or CONSTRAINT"] --> D
```

For a fixed-time session only the room varies.

### 6.3 Pseudocode

This is a simplified form of `Scheduler.generateTimetable()`.

```text
clear timetable
sessions = theory and laboratory blocks of all courses
fixed    = sessions whose course has a valid FixedTime request
flexible = other sessions, sorted by theory first, duration desc, enrollment desc

for each session in fixed:                               // Phase 1
    for each room (only the requested room, if any):
        if validateHardConstraints(session, requestedSlot, room) passes:
            record assignment; add soft-constraint warnings
            continue with next session
    record session as unscheduled with problem type and reason

for each session in flexible:                            // Phase 2
    for each day from Monday to Friday:
        for each start hour from 9 to 17 - duration:
            for each room (only the requested room, if any):
                skip room if type is wrong or capacity is too small
                if validateHardConstraints(session, slot, room) passes:
                    record assignment; add soft-constraint warnings
                    continue with next session
    record session as unscheduled with problem type and reason
```

### 6.4 Where Each Constraint Is Checked

| ID | Constraint | Checked in |
|---|---|---|
| HC-01 | Instructor conflict | `ConstraintChecker.validateHardConstraints()`, using `TimeSlot.overlapsWith()` |
| HC-02 | Room conflict | `ConstraintChecker.validateHardConstraints()`, using `TimeSlot.overlapsWith()` |
| HC-03 | Year-group conflict | `ConstraintChecker.validateHardConstraints()`, using `TimeSlot.overlapsWith()` |
| HC-04 | Working hours | `ConstraintChecker.validateHardConstraints()`, using `TimeSlot.isWithinWorkingHours()` |
| HC-05 | Room capacity | `ConstraintChecker.validateHardConstraints()`; also filtered in Phase 2 |
| HC-06 | Room type | `ConstraintChecker.validateHardConstraints()`; also filtered in Phase 2 |
| HC-07 | Instructor availability | `ConstraintChecker.validateHardConstraints()`, using `Instructor.isAvailableAt()` |
| HC-08 | Fixed requirements | `Scheduler.generateTimetable()`: only the requested slot and room are tried |
| HC-09 | Room availability | `ConstraintChecker.validateHardConstraints()`, using `Room.isAvailableAt()` |
| SC-01 to SC-03 | Preferences | `ConstraintChecker.checkSoftConstraints()` |
| SC-04 | Consecutive hours | Guaranteed by `TimeSlot`: one start hour and one duration |

### 6.5 Known Limitations

- **No backtracking.** An early assignment can take a slot or room that a later session needs, so a session may stay unscheduled even though a complete timetable exists.
- **No optimization.** The earliest valid slot is used. Warnings are not minimized and sessions are not spread across the week.
- **Requests.** Preferred requests are treated as mandatory during generation, and manual modification does not check fixed-time or specific-room requests (D-01). A request applies to both blocks of a course (D-02).
- **Gap warnings.** A session of 3 to 5 hours produces a false SC-03 warning, because it is compared with itself (D-07).
- **Room maintenance.** `Room` supports unavailable hours, but `rooms.csv` has no field for them (D-06).
- **Year groups.** Students who take courses from more than one year are not modeled.

## 7. Conflict Detection and Handling

| Problem | During generation | During manual modification |
|---|---|---|
| Instructor, room, or year group is busy (HC-01, HC-02, HC-03) | The next room, hour, or day is tried. | The change is rejected and the current assignment is kept. |
| Instructor or room is unavailable (HC-07, HC-09) | The next room, hour, or day is tried. | The change is rejected. |
| Room is too small or of the wrong type (HC-05, HC-06) | The room is skipped. If no room fits, the session is reported as unscheduled. | The change is rejected. |
| Fixed time cannot be used (HC-08) | No other time is tried; the session is reported as unscheduled. | Not checked (D-01). |
| Soft constraint is broken | The assignment is accepted and a warning is recorded. | The warning is shown before the user confirms. |

Messages from the sample data:

```text
[FAIL] SENG305-T    CONSTRAINT: HC-07: Instructor Dr. Sahin is unavailable
                    during Friday 09:00-12:00
[FAIL] SENG101-T    NO_ROOM: HC-05: no classroom with capacity >= 70
[WARN] SC-02: SENG301-T placed at 13:00; Dr. Aksoy prefers morning hours.
[X] Hard constraint violated: HC-03: Year-Group conflict (Year 2 already has
    SENG201-T scheduled at Monday 09:00-12:00).
```

## 8. User Interface Design

`ConsoleUI.start()` shows the menu and calls one private handler for each option.

| Menu option | Handler in `ConsoleUI` | Main call | Requirements |
|---|---|---|---|
| 1. Load input data | `handleLoadData()` | `FileParser` parse methods | FR-01, FR-02 |
| 2. Generate timetable automatically | `handleGenerateTimetable()` | `Scheduler.generateTimetable()` | FR-03 |
| 3. View timetable by year group | `handleViewYearTimetable()` | `Exporter.renderYearGrid()` | FR-04 |
| 4. View all scheduled sessions | `handleViewAllScheduled()` | `Timetable.getAllAssignments()` | FR-05 |
| 5. View unscheduled sessions and warnings | `handleViewUnscheduledAndWarnings()` | `Timetable.getUnscheduledSessions()`, `Timetable.getWarnings()` | FR-05 |
| 6. Modify / remove an assignment | `handleManualModification()` | `ConstraintChecker.validateHardConstraints()` | FR-06 |
| 7. Generate classroom request email | `handleClassroomRequestEmail()` | `EmailDraftService.generateClassroomRequestDraft()` | FR-07 |
| 8. Save timetable to file | `handleSaveTimetable()` | `Exporter` export methods | FR-08 |
| 0. Exit | `start()` | Ends the menu loop | FR-09 |

Option 6 moves a scheduled session. Removing a session is not implemented (D-05).

## 9. Requirements Traceability

Tests T1–T18 are in `tests/TimetableTestSuite.java` and are described in `docs/testing/test-results.md`. All 18 pass. "Console run" means the menu option was used with the sample data; "Review" means the code was read but there is no dedicated test.

| Requirement | Implemented in | Verified by | Status |
|---|---|---|---|
| FR-01 | `FileParser` | Console run | Met |
| FR-02 | `FileParser` | T15, T16, console run, review | Partly met: D-03, D-04 |
| FR-03 | `Scheduler.generateTimetable()` | T10, T11, T17, T18, console run | Partly met: D-02 |
| FR-04 | `Exporter.renderYearGrid()` | Console run | Met |
| FR-05 | `ConsoleUI`, `Timetable` | Console run | Met |
| FR-06 | `ConsoleUI`, `ConstraintChecker` | T9, console run | Partly met: D-01, D-05 |
| FR-07 | `EmailDraftService` | Console run | Met |
| FR-08 | `Exporter` | T13, console run | Met |
| FR-09 | `ConsoleUI`, `FileParser` | Console run with invalid inputs | Met |
| HC-01 | `ConstraintChecker` | T7 | Met |
| HC-02 | `ConstraintChecker` | T1, T2, T6 | Met |
| HC-03 | `ConstraintChecker` | T8 | Met |
| HC-04 | `ConstraintChecker`, `TimeSlot` | T3 | Met |
| HC-05 | `ConstraintChecker` | T4 | Met |
| HC-06 | `ConstraintChecker` | T5 | Met |
| HC-07 | `ConstraintChecker`, `Instructor` | T16, T17 | Met |
| HC-08 | `Scheduler` | T10, T14 | Partly met: D-01 |
| HC-09 | `ConstraintChecker`, `Room` | Review | Partly met: D-06 |
| SC-01 | `ConstraintChecker` | Review | Met |
| SC-02 | `ConstraintChecker` | T12 | Met |
| SC-03 | `ConstraintChecker` | Console run | Partly met: D-07 |
| SC-04 | `TimeSlot` | Review | Met by design |

The verification of NFR-01 to NFR-05 is given in SRS Section 5.1.

## 10. Changes from the Previous Version

| Section | Change | Reason |
|---|---|---|
| 2, 3, 4 | Classes and diagrams replaced with those in the code. For example, `FileParser` replaces the planned loader and four parsers, and `Session` with `SessionType` replaces the planned theory and laboratory subclasses. | The implementation needed fewer classes than planned. |
| 5 | Planned lookup matrices, secondary maps, and one method per constraint removed; text comparison added. | Not used in the implementation; department data is small enough for simple lists. |
| 6.1, 6.3 | Rooms are tried in file order, not from smallest to largest. Theory-first ordering added. | Matches the implemented algorithm. |
| 6.1 | Rule for choosing `NO_ROOM` or `CONSTRAINT` stated. | The classification was corrected in the final code. |
| 6.5 | Limitations extended. | Found during final testing. |
| 7, 8 | Messages, handlers, and method names updated. | Matches the implemented interface. |
| 9 | Planned test cases replaced with the actual tests T1–T18; HC-09 is no longer listed as tested. | Traceability must refer to existing tests. |

## AI-Use Declaration

| Version | Tool | Used for | How the result was checked |
|---|---|---|---|
| 1.0 | Gemini / LLM assistant | Structuring the document according to the SDD template and drafting class and method descriptions from the SRS. | Compared with SRS 1.0. |
| 2.0 | LLM assistant | Updating the document to match the source code. | Class and method names were compared with the source code, and the test suite was run. |
