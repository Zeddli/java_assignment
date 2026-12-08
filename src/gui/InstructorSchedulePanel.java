package gui;

import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import model.*;
import util.ValidationException;

public class InstructorSchedulePanel extends InstructorPanel {
    public InstructorSchedulePanel(User user) {
        super(user, "Manage Class Schedule", "Class ID", "Discipline", "Date", "Start", "End", "Room", "Capacity", "Booked", "Available", "Fee (RM)", "Status");
        button("Add class", false, () -> edit(null));
        button("Update", true, () -> edit(selectedId()));
        button("Cancel class", true, () -> {
            String id = selectedId();
            if (confirm("Cancel " + id + "? Students will no longer be able to book it.\nExisting bookings and payments remain for history and refund follow-up.")) {
                service.cancelClass(id); reload(); info(id + " cancelled.");
            }
        });
        button("View roster", true, () -> showRoster(selectedId()));
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) runAction(() -> showRoster(selectedId()));
            }
        });
        reload();
    }
    /** Additional feature: list of students booked into the selected class. */
    private void showRoster(String id) throws ValidationException {
        new ClassRosterDialog(SwingUtilities.getWindowAncestor(this), service, service.findClass(id)).setVisible(true);
    }
    @Override protected void loadRows() {
        for (ClassSession c : service.schedules()) {
            if (!matches(c.getId(), c.getDiscipline(), c.getDate(), c.getRoom(), c.getStatus())) continue;
            int booked = service.booked(c.getId());
            table.addRow(c.getId(), c.getDiscipline(), c.getDate(), c.getStartTime(), c.getEndTime(), c.getRoom(),
                    c.getCapacity(), booked, c.isCancelled() || c.hasStarted() ? 0 : Math.max(0, c.getCapacity() - booked), c.getFee(), c.getStatus());
        }
        info(table.getRowCount() + " classes shown. Search by ID, discipline, date, room or status.");
    }
    private void edit(String id) throws ValidationException {
        ClassSession c = null;
        if (id != null) {
            for (ClassSession candidate : service.schedules()) if (candidate.getId().equals(id)) c = candidate;
            if (c == null) throw new ValidationException("Class no longer exists. Refresh and retry.");
        }
        JTextField discipline = new JTextField(c == null ? "" : c.getDiscipline());
        JTextField date = new JTextField(c == null ? LocalDate.now().plusDays(1).toString() : c.getDate());
        JTextField start = new JTextField(c == null ? "18:00" : c.getStartTime());
        JTextField end = new JTextField(c == null ? "19:30" : c.getEndTime());
        JTextField room = new JTextField(c == null ? "" : c.getRoom());
        JTextField capacity = new JTextField(c == null ? "10" : String.valueOf(c.getCapacity()));
        JTextField fee = new JTextField(c == null ? "40.00" : String.valueOf(c.getFee()));
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        field(form, "Discipline", discipline); field(form, "Date (YYYY-MM-DD)", date);
        field(form, "Start (HH:mm)", start); field(form, "End (HH:mm)", end);
        field(form, "Room", room); field(form, "Capacity", capacity); field(form, "Fee (RM)", fee);
        while (JOptionPane.showConfirmDialog(this, form, id == null ? "Add class" : "Update " + id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                ClassSession saved = service.saveClass(id, discipline.getText(), date.getText().trim(), start.getText().trim(),
                        end.getText().trim(), room.getText(), capacity.getText(), fee.getText());
                reload(); info(saved.getId() + " saved."); return;
            } catch (ValidationException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Check class details", JOptionPane.WARNING_MESSAGE); }
        }
    }
}
