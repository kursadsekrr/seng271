import model.*;
import scheduler.ConstraintChecker;
import scheduler.Scheduler;
import io.Exporter;
import io.FileParser;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TimetableTestSuite {
    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        testTimeSlotOverlap();
        testWorkingHours();
        testRoomCapacity();
        testRoomType();
        testRoomConflict();
        testInstructorConflict();
        testYearGroupConflict();
        testManualReassignmentIgnoresSelf();
        testFixedTimeScheduling();
        testNoRoomClassification();
        testSoftConstraintWarnings();
        testExportFiles();
        testTurkishLocaleParsing();
        testFixedTimeConflictClassification();
        testFlexibleConflictClassification();

        System.out.printf("Tests: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testTimeSlotOverlap() {
        TimeSlot a = new TimeSlot(DayOfWeekEnum.MONDAY, 9, 3);
        TimeSlot b = new TimeSlot(DayOfWeekEnum.MONDAY, 11, 2);
        TimeSlot c = new TimeSlot(DayOfWeekEnum.TUESDAY, 11, 2);
        assertTrue("T1: overlapping slots detected", a.overlapsWith(b));
        assertTrue("T2: separate days do not overlap", !a.overlapsWith(c));
    }

    private static void testWorkingHours() {
        ConstraintChecker checker = new ConstraintChecker();
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        Session session = new Session("T1", SessionType.THEORY, 2, 20, instructor, 1);
        Room room = new Room("A1", "Main", 50, RoomType.CLASSROOM);

        String error = checker.validateHardConstraints(
                session,
                new TimeSlot(DayOfWeekEnum.MONDAY, 16, 2),
                room,
                new Timetable(),
                null);
        assertTrue("T3: session outside 09:00-17:00 rejected", error != null && error.startsWith("HC-04"));
    }

    private static void testRoomCapacity() {
        ConstraintChecker checker = new ConstraintChecker();
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        Session session = new Session("T1", SessionType.THEORY, 1, 60, instructor, 1);
        Room room = new Room("A1", "Main", 30, RoomType.CLASSROOM);

        String error = checker.validateHardConstraints(
                session,
                new TimeSlot(DayOfWeekEnum.MONDAY, 9, 1),
                room,
                new Timetable(),
                null);
        assertTrue("T4: insufficient room capacity rejected", error != null && error.startsWith("HC-05"));
    }

    private static void testRoomType() {
        ConstraintChecker checker = new ConstraintChecker();
        Session theory = new Session("T1", SessionType.THEORY, 1, 20, null, 1);
        Room lab = new Room("B1", "Engineering", 30, RoomType.LABORATORY);

        String error = checker.validateHardConstraints(
                theory,
                new TimeSlot(DayOfWeekEnum.MONDAY, 9, 1),
                lab,
                new Timetable(),
                null);
        assertTrue("T5: theory session cannot use laboratory", error != null && error.startsWith("HC-06"));
    }

    private static void testRoomConflict() {
        ConstraintChecker checker = new ConstraintChecker();
        Timetable timetable = new Timetable();
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        Room room = new Room("A1", "Main", 50, RoomType.CLASSROOM);
        Session existing = new Session("T1", SessionType.THEORY, 2, 20, instructor, 1);
        Session candidate = new Session("T2", SessionType.THEORY, 2, 20, instructor, 1);
        timetable.addAssignment(new Assignment(
                existing,
                new TimeSlot(DayOfWeekEnum.MONDAY, 9, 2),
                room));

        String error = checker.validateHardConstraints(
                candidate,
                new TimeSlot(DayOfWeekEnum.MONDAY, 10, 2),
                room,
                timetable,
                null);
        assertTrue("T6: room conflict detected", error != null && error.startsWith("HC-02"));
    }

    private static void testInstructorConflict() {
        ConstraintChecker checker = new ConstraintChecker();
        Timetable timetable = new Timetable();
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        Room r1 = new Room("A1", "Main", 50, RoomType.CLASSROOM);
        Room r2 = new Room("A2", "Main", 50, RoomType.CLASSROOM);
        Session existing = new Session("T1", SessionType.THEORY, 2, 20, instructor, 1);
        Session candidate = new Session("T2", SessionType.THEORY, 2, 20, instructor, 2);
        timetable.addAssignment(new Assignment(
                existing,
                new TimeSlot(DayOfWeekEnum.MONDAY, 9, 2),
                r1));

        String error = checker.validateHardConstraints(
                candidate,
                new TimeSlot(DayOfWeekEnum.MONDAY, 10, 2),
                r2,
                timetable,
                null);
        assertTrue("T7: instructor conflict detected", error != null && error.startsWith("HC-01"));
    }

    private static void testYearGroupConflict() {
        ConstraintChecker checker = new ConstraintChecker();
        Timetable timetable = new Timetable();
        Instructor i1 = new Instructor("I1", "Instructor 1", "None");
        Instructor i2 = new Instructor("I2", "Instructor 2", "None");
        Room r1 = new Room("A1", "Main", 50, RoomType.CLASSROOM);
        Room r2 = new Room("A2", "Main", 50, RoomType.CLASSROOM);
        Session existing = new Session("T1", SessionType.THEORY, 2, 20, i1, 1);
        Session candidate = new Session("T2", SessionType.THEORY, 2, 20, i2, 1);
        timetable.addAssignment(new Assignment(
                existing,
                new TimeSlot(DayOfWeekEnum.MONDAY, 9, 2),
                r1));

        String error = checker.validateHardConstraints(
                candidate,
                new TimeSlot(DayOfWeekEnum.MONDAY, 10, 2),
                r2,
                timetable,
                null);
        assertTrue("T8: year-group conflict detected", error != null && error.startsWith("HC-03"));
    }

    private static void testManualReassignmentIgnoresSelf() {
        ConstraintChecker checker = new ConstraintChecker();
        Timetable timetable = new Timetable();
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        Room room = new Room("A1", "Main", 50, RoomType.CLASSROOM);
        Session session = new Session("T1", SessionType.THEORY, 2, 20, instructor, 1);
        timetable.addAssignment(new Assignment(
                session,
                new TimeSlot(DayOfWeekEnum.MONDAY, 9, 2),
                room));

        String error = checker.validateHardConstraints(
                session,
                new TimeSlot(DayOfWeekEnum.MONDAY, 10, 2),
                room,
                timetable,
                null);
        assertTrue("T9: manual reassignment ignores the current session", error == null);
    }

    private static void testFixedTimeScheduling() {
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        Course course = new Course("TST101", "Test Course", 1, "I1", 2, 0, 20, RoomType.CLASSROOM);
        Room room = new Room("A1", "Main", 50, RoomType.CLASSROOM);
        List<SpecialConstraint> constraints = new ArrayList<>();
        constraints.add(new SpecialConstraint("TST101", "FixedTime", "Wed 13:00-15:00", true));
        Timetable timetable = new Timetable();

        new Scheduler().generateTimetable(
                List.of(course),
                List.of(instructor),
                List.of(room),
                constraints,
                timetable);

        Assignment assignment = timetable.getAssignment("TST101-T");
        assertTrue("T10: fixed-time session is scheduled",
                assignment != null &&
                assignment.getTimeSlot().getDay() == DayOfWeekEnum.WEDNESDAY &&
                assignment.getTimeSlot().getStartHour() == 13);
    }

    private static void testNoRoomClassification() {
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        Course course = new Course("TST101", "Test Course", 1, "I1", 1, 0, 80, RoomType.CLASSROOM);
        Room room = new Room("A1", "Main", 50, RoomType.CLASSROOM);
        Timetable timetable = new Timetable();

        new Scheduler().generateTimetable(
                List.of(course),
                List.of(instructor),
                List.of(room),
                List.of(),
                timetable);

        assertTrue("T11: capacity deficit is classified as NO_ROOM",
                timetable.getUnscheduledSessions().size() == 1 &&
                timetable.getUnscheduledSessions().get(0).getProblemType() == UnscheduledReason.ProblemType.NO_ROOM);
    }

    private static void testSoftConstraintWarnings() {
        Timetable timetable = new Timetable();
        Instructor instructor = new Instructor("I1", "Test Instructor", "Afternoon");
        Session session = new Session("TST101-T", SessionType.THEORY, 2, 20, instructor, 1);
        Room room = new Room("A1", "Main", 50, RoomType.CLASSROOM);
        List<String> warnings = new ConstraintChecker().checkSoftConstraints(
                session,
                new TimeSlot(DayOfWeekEnum.MONDAY, 9, 2),
                room,
                timetable);

        assertTrue("T12: instructor preference creates SC-02 warning",
                warnings.stream().anyMatch(w -> w.startsWith("SC-02")));
    }

    private static void testExportFiles() throws Exception {
        Timetable timetable = new Timetable();
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        Session session = new Session("TST101-T", SessionType.THEORY, 2, 20, instructor, 1);
        Room room = new Room("A1", "Main", 50, RoomType.CLASSROOM);
        timetable.addAssignment(new Assignment(
                session,
                new TimeSlot(DayOfWeekEnum.MONDAY, 9, 2),
                room));

        File directory = Files.createTempDirectory("seng271-test").toFile();
        File year = new File(directory, "year.txt");
        File csv = new File(directory, "complete.csv");
        File txt = new File(directory, "complete.txt");
        File summary = new File(directory, "summary.txt");

        Exporter.exportYearTimetable(timetable, 1, year);
        Exporter.exportCompleteTimetable(timetable, csv, txt);
        Exporter.exportSummary(timetable, summary);

        assertTrue("T13: export files are created",
                year.isFile() && csv.isFile() && txt.isFile() && summary.isFile());
    }

    private static void testTurkishLocaleParsing() throws Exception {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertTrue("T14: Fri is recognized under Turkish settings",
                    DayOfWeekEnum.fromString("Fri") == DayOfWeekEnum.FRIDAY);

            File directory = Files.createTempDirectory("seng271-test").toFile();
            File instructors = new File(directory, "instructors.txt");
            File rooms = new File(directory, "rooms.csv");
            Files.writeString(instructors.toPath(),
                    "InstructorID,FullName,UnavailableDays,PreferredTimes\nI1,Test Instructor,Fri 09:00-17:00,None\n");
            Files.writeString(rooms.toPath(), "RoomID,Building,Capacity,RoomType\nA1,Main,50,Classroom\n");

            FileParser parser = new FileParser();
            List<Instructor> loaded = parser.parseInstructors(instructors);
            List<Room> loadedRooms = parser.parseRooms(rooms);
            assertTrue("T15: header lines are skipped under Turkish settings",
                    loaded.size() == 1 && loadedRooms.size() == 1 && parser.getParsingWarnings().isEmpty());
            assertTrue("T16: Friday unavailability is loaded under Turkish settings",
                    !loaded.get(0).isAvailableAt(new TimeSlot(DayOfWeekEnum.FRIDAY, 9, 3)));
        } finally {
            Locale.setDefault(original);
        }
    }

    private static void testFixedTimeConflictClassification() {
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        instructor.addUnavailableSlot(new TimeSlot(DayOfWeekEnum.FRIDAY, 9, 8));
        Course course = new Course("TST101", "Test Course", 1, "I1", 3, 0, 40, RoomType.CLASSROOM);
        Timetable timetable = new Timetable();

        new Scheduler().generateTimetable(
                List.of(course),
                List.of(instructor),
                List.of(new Room("A1", "Main", 50, RoomType.CLASSROOM),
                        new Room("A2", "Main", 30, RoomType.CLASSROOM),
                        new Room("B1", "Engineering", 50, RoomType.LABORATORY)),
                List.of(new SpecialConstraint("TST101", "FixedTime", "Friday 09:00-12:00", true)),
                timetable);

        assertTrue("T17: unavailable instructor at a fixed time is classified as CONSTRAINT",
                isConstraintFailure(timetable));
    }

    private static void testFlexibleConflictClassification() {
        Instructor instructor = new Instructor("I1", "Test Instructor", "None");
        for (DayOfWeekEnum day : DayOfWeekEnum.values()) {
            instructor.addUnavailableSlot(new TimeSlot(day, 9, 8));
        }
        Course course = new Course("TST101", "Test Course", 1, "I1", 2, 0, 40, RoomType.CLASSROOM);
        Timetable timetable = new Timetable();

        new Scheduler().generateTimetable(
                List.of(course),
                List.of(instructor),
                List.of(new Room("A1", "Main", 50, RoomType.CLASSROOM),
                        new Room("A2", "Main", 30, RoomType.CLASSROOM)),
                List.of(),
                timetable);

        assertTrue("T18: conflict is classified as CONSTRAINT although another room is too small",
                isConstraintFailure(timetable));
    }

    private static boolean isConstraintFailure(Timetable timetable) {
        return timetable.getUnscheduledSessions().size() == 1 &&
                timetable.getUnscheduledSessions().get(0).getProblemType() == UnscheduledReason.ProblemType.CONSTRAINT &&
                timetable.getUnscheduledSessions().get(0).getDetails().startsWith("HC-07");
    }

    private static void assertTrue(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }
}
