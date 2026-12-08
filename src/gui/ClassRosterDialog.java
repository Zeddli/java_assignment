package gui;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import model.AttendanceRecord;
import model.Booking;
import model.ClassSession;
import repository.UserRepository;
import service.InstructorService;
import util.ValidationException;

/**
 * Additional feature for the Instructor: the class roster.
 * Shows who has booked one of the instructor's classes, whether each student has paid,
 * and the attendance recorded by the Attendance Officer. Read-only: nothing is changed here.
 */
public class ClassRosterDialog extends JDialog {

    public ClassRosterDialog(Window owner, InstructorService service, ClassSession c) throws ValidationException {
        super(owner, "Class roster · " + c.getId() + " " + c.getDiscipline(), ModalityType.APPLICATION_MODAL);
        setSize(760, 460);
        setLocationRelativeTo(owner);

        List<Booking> roster = service.roster(c.getId());
        UserRepository users = new UserRepository();
        SortableTable table = new SortableTable("Booking ID", "Student ID", "Student name", "Booked at", "Payment", "Attendance");
        InstructorTheme.styleTable(table);
        int paid = 0, attended = 0, absent = 0;
        for (Booking b : roster) {
            if (b.isPaid()) paid++;
            String attendance;
            AttendanceRecord r = service.attendanceOf(b.getId());
            if (r != null) {
                attendance = r.getStatus();
                if ("ABSENT".equals(r.getStatus())) absent++; else attended++;
            } else if (!c.hasStarted()) {
                attendance = "Class not started";
            } else {
                attendance = b.isPaid() ? "Not recorded" : "Not eligible (unpaid)";
            }
            table.addRow(b.getId(), b.getStudentId(), users.nameOf(b.getStudentId()), b.getBookedAt(),
                    b.getPaymentStatus(), attendance);
        }

        StatCard cBooked = new StatCard("Booked / capacity");
        cBooked.setValue(roster.size() + " / " + c.getCapacity());
        StatCard cPaid = new StatCard("Paid");
        cPaid.setValue(String.valueOf(paid));
        StatCard cUnpaid = new StatCard("Unpaid");
        cUnpaid.setValue(String.valueOf(roster.size() - paid));
        StatCard cAttended = new StatCard("Present + late");
        cAttended.setValue(String.valueOf(attended));
        StatCard cAbsent = new StatCard("Absent");
        cAbsent.setValue(String.valueOf(absent));
        JPanel cards = new JPanel(new GridLayout(1, 5, 8, 0));
        cards.setOpaque(false);
        for (StatCard card : new StatCard[]{cBooked, cPaid, cUnpaid, cAttended, cAbsent}) {
            card.setBackground(Color.WHITE);
            cards.add(card);
        }

        JLabel heading = InstructorTheme.heading(c.getId() + " · " + c.getDiscipline());
        JLabel info = new JLabel(c.getDate() + "  ·  " + c.getStartTime() + " - " + c.getEndTime()
                + "  ·  " + c.getRoom() + "  ·  RM " + String.format("%.2f", c.getFee()) + "  ·  " + c.getStatus());
        info.setForeground(InstructorTheme.MUTED);
        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1)); titles.setOpaque(false);
        titles.add(heading); titles.add(info);
        north.add(titles, BorderLayout.NORTH);
        north.add(cards, BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(InstructorTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);

        JLabel note = new JLabel(statusLine(c, roster.size(), paid, attended + absent));
        note.setForeground(InstructorTheme.MUTED);
        JButton close = InstructorTheme.primaryButton("Close");
        close.addActionListener(e -> dispose());
        JPanel south = new JPanel(new BorderLayout()); south.setOpaque(false);
        south.add(note, BorderLayout.WEST);
        south.add(close, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 10, 14));
        root.add(north, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(close);
    }

    /** Status line under the table, based on what has actually been recorded for this class. */
    private static String statusLine(ClassSession c, int booked, int paid, int recorded) {
        if (booked == 0) return "No students have booked this class yet.";
        if (c.isCancelled()) return booked + " students booked. This class has been cancelled.";
        if (!c.hasStarted()) return booked + " students booked. Class has not started yet. Attendance will be recorded by the Attendance Officer.";
        if (paid == 0) return booked + " students booked. No paid students, so no attendance can be recorded.";
        if (recorded == 0) return booked + " students booked. Attendance not recorded yet (0 of " + paid + " paid students).";
        return booked + " students booked. Attendance recorded for " + recorded + " of " + paid + " paid students.";
    }
}
