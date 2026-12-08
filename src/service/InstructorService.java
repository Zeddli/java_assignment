package service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import model.*;
import repository.*;
import util.ValidationException;

/** Business rules and ownership checks, independent of Swing. */
public class InstructorService {
    private final User instructor;
    private final ClassRepository classes = new ClassRepository();
    private final BookingRepository bookings = new BookingRepository();
    private final FacilityProblemRepository problems = new FacilityProblemRepository();
    private final InstructorRatingRepository ratings = new InstructorRatingRepository();
    private final AttendanceRepository attendance = new AttendanceRepository();
    public InstructorService(User user) {
        if (user == null || user.getRole() != Role.INSTRUCTOR) throw new IllegalArgumentException("Instructor required.");
        instructor = user;
    }
    public List<ClassSession> schedules() {
        return classes.findAll().stream().filter(c -> c.getInstructorId().equals(instructor.getId()))
                .sorted(Comparator.comparing(ClassSession::getDate).thenComparing(ClassSession::getStartTime))
                .collect(Collectors.toList());
    }
    public int booked(String classId) {
        return (int) bookings.findAll().stream().filter(b -> b.getClassId().equals(classId) && b.isBooked()).count();
    }
    public List<FacilityProblem> problems() {
        return problems.findAll().stream().filter(p -> p.getInstructorId().equals(instructor.getId())).collect(Collectors.toList());
    }
    public List<InstructorRating> ratings() {
        return ratings.findAll().stream().filter(r -> r.getInstructorId().equals(instructor.getId())).collect(Collectors.toList());
    }
    /** Additional feature: active bookings of one of this instructor's classes, oldest booking first. */
    public List<Booking> roster(String classId) throws ValidationException {
        ownedClass(classId);
        return bookings.findAll().stream().filter(b -> b.getClassId().equals(classId) && b.isBooked())
                .sorted(Comparator.comparing(Booking::getBookedAt)).collect(Collectors.toList());
    }
    /** Attendance recorded by the Attendance Officer for a booking, or null if not recorded yet. */
    public AttendanceRecord attendanceOf(String bookingId) {
        return attendance.findByBooking(bookingId);
    }
    public ClassSession findClass(String classId) throws ValidationException {
        return ownedClass(classId);
    }
    private String text(String value, String label, int max) throws ValidationException {
        String s = value == null ? "" : value.trim();
        if (s.isEmpty() || s.length() > max || s.contains("|") || s.contains("\n") || s.contains("\r"))
            throw new ValidationException(label + " is required (max " + max + " characters; no | or line breaks).");
        return s;
    }
    private ClassSession ownedClass(String id) throws ValidationException {
        ClassSession c = classes.findById(id);
        if (c == null || !c.getInstructorId().equals(instructor.getId())) throw new ValidationException("Class not found for this instructor.");
        return c;
    }
    private void editable(ClassSession c) throws ValidationException {
        if (c.isCancelled() || c.hasStarted()) throw new ValidationException("Started or cancelled classes cannot be changed.");
    }
    public ClassSession saveClass(String id, String discipline, String date, String start, String end,
            String room, String capacityText, String feeText) throws ValidationException {
        ClassSession old = id == null ? null : ownedClass(id);
        if (old != null) editable(old);
        discipline = text(discipline, "Discipline", 80); room = text(room, "Room", 80);
        LocalDate day; LocalTime from, to; int capacity; double fee;
        try {
            if (!date.matches("\\d{4}-\\d{2}-\\d{2}") || !start.matches("\\d{2}:\\d{2}") || !end.matches("\\d{2}:\\d{2}")) throw new IllegalArgumentException();
            day = LocalDate.parse(date); from = LocalTime.parse(start); to = LocalTime.parse(end);
        } catch (RuntimeException e) { throw new ValidationException("Use a valid date YYYY-MM-DD and times HH:mm."); }
        if (!LocalDateTime.of(day, from).isAfter(LocalDateTime.now())) throw new ValidationException("Class must start in the future.");
        if (!to.isAfter(from)) throw new ValidationException("End time must be after start time on the same day.");
        try { capacity = Integer.parseInt(capacityText.trim()); }
        catch (RuntimeException e) { throw new ValidationException("Capacity must be a positive whole number."); }
        if (capacity < 1) throw new ValidationException("Capacity must be positive.");
        try { fee = Double.parseDouble(feeText.trim()); }
        catch (RuntimeException e) { throw new ValidationException("Fee must be a non-negative amount."); }
        if (!Double.isFinite(fee) || fee < 0 || fee > 1000000 || Math.abs(fee * 100 - Math.rint(fee * 100)) > 0.00001)
            throw new ValidationException("Fee must be between 0 and 1000000, with up to two decimals.");
        int count = old == null ? 0 : booked(id);
        if (capacity < count) throw new ValidationException("Capacity cannot be below " + count + " active bookings.");
        // Keep existing booking and payment agreements intact.
        if (count > 0 && (Double.compare(fee, old.getFee()) != 0 || !discipline.equals(old.getDiscipline())))
            throw new ValidationException("Discipline and fee cannot change while students are booked.");
        for (ClassSession c : classes.findAll()) {
            if (c.getId().equals(id) || c.isCancelled() || !c.getDate().equals(day.toString())) continue;
            if (from.isBefore(LocalTime.parse(c.getEndTime())) && to.isAfter(LocalTime.parse(c.getStartTime()))
                    && (c.getInstructorId().equals(instructor.getId()) || c.getRoom().equalsIgnoreCase(room)))
                throw new ValidationException("Schedule overlaps " + c.getId() + " for this instructor or room.");
        }
        ClassSession saved = new ClassSession(old == null ? classes.nextId("CLS") : id, instructor.getId(),
                discipline, day.toString(), from.toString(), to.toString(), room, capacity, fee, count >= capacity ? "FULL" : "OPEN");
        if (old == null) classes.add(saved); else if (!classes.update(saved)) throw new ValidationException("Class no longer exists. Refresh and retry.");
        return saved;
    }
    public void cancelClass(String id) throws ValidationException {
        ClassSession c = ownedClass(id); editable(c);
        // Retain bookings/payments for history and the Student team's cancellation/refund workflow.
        if (!classes.update(new ClassSession(c.getId(), c.getInstructorId(), c.getDiscipline(), c.getDate(),
                c.getStartTime(), c.getEndTime(), c.getRoom(), c.getCapacity(), c.getFee(), "CANCELLED")))
            throw new ValidationException("Class no longer exists.");
    }
    private FacilityProblem ownedProblem(String id) throws ValidationException {
        FacilityProblem p = problems.findById(id);
        if (p == null || !p.getInstructorId().equals(instructor.getId())) throw new ValidationException("Problem not found for this instructor.");
        return p;
    }
    public FacilityProblem saveProblem(String id, String room, String category, String description) throws ValidationException {
        FacilityProblem old = id == null ? null : ownedProblem(id);
        FacilityProblem p = new FacilityProblem(old == null ? problems.nextId("ISS") : id, instructor.getId(),
                text(room, "Room/location", 80), text(category, "Category", 80), text(description, "Description", 1000),
                old == null ? "OPEN" : old.getStatus(), old == null ? LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) : old.getReportedAt(),
                old == null ? "" : old.getResolution());
        if (old == null) problems.add(p); else if (!problems.update(p)) throw new ValidationException("Problem no longer exists.");
        return p;
    }
    public void deleteProblem(String id) throws ValidationException {
        ownedProblem(id);
        if (!problems.delete(id)) throw new ValidationException("Problem no longer exists.");
    }
}
