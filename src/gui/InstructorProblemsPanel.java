package gui;

import java.awt.*;
import javax.swing.*;
import model.*;
import util.ValidationException;

public class InstructorProblemsPanel extends InstructorPanel {
    public InstructorProblemsPanel(User user) {
        super(user, "Issue Facility Problem", "Issue ID", "Location", "Category", "Description", "Status", "Reported at", "Resolution");
        table.getColumnModel().getColumn(3).setPreferredWidth(280);
        table.getColumnModel().getColumn(6).setPreferredWidth(220);
        button("Report problem", false, () -> edit(null));
        button("Update", true, () -> edit(selectedId()));
        button("Delete", true, () -> {
            String id = selectedId();
            if (confirm("Permanently delete " + id + " and its facility follow-up details?")) {
                service.deleteProblem(id); reload(); info(id + " deleted.");
            }
        });
        reload();
    }
    @Override protected void loadRows() {
        for (FacilityProblem p : service.problems()) {
            if (matches(p.getId(), p.getRoom(), p.getCategory(), p.getDescription(), p.getStatus(), p.getReportedAt(), p.getResolution()))
                table.addRow(p.getId(), p.getRoom(), p.getCategory(), p.getDescription(), p.getStatus(), p.getReportedAt(), p.getResolution());
        }
        info(table.getRowCount() + " problems shown. Status and resolution are maintained by the Facilities Officer.");
    }
    private void edit(String id) throws ValidationException {
        FacilityProblem p = null;
        if (id != null) {
            for (FacilityProblem candidate : service.problems()) if (candidate.getId().equals(id)) p = candidate;
            if (p == null) throw new ValidationException("Problem no longer exists. Refresh and retry.");
        }
        JTextField location = new JTextField(p == null ? "" : p.getRoom());
        JComboBox<String> category = new JComboBox<>(new String[]{"Damaged mats", "Broken equipment", "Lighting", "Air conditioning", "Damaged room", "Other"});
        category.setEditable(true);
        if (p != null) category.setSelectedItem(p.getCategory());
        JTextArea description = new JTextArea(p == null ? "" : p.getDescription(), 5, 25);
        description.setLineWrap(true); description.setWrapStyleWord(true);
        JPanel form = new JPanel(new BorderLayout(8, 8));
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        field(fields, "Room / location", location); field(fields, "Category", category);
        form.add(fields, BorderLayout.NORTH);
        JPanel detail = new JPanel(new BorderLayout()); detail.add(InstructorTheme.fieldLabel("Description (one paragraph, max 1000 characters)"), BorderLayout.NORTH);
        description.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        JScrollPane descScroll = new JScrollPane(description); descScroll.setBorder(BorderFactory.createLineBorder(InstructorTheme.NAVY));
        detail.add(descScroll, BorderLayout.CENTER); form.add(detail, BorderLayout.CENTER);
        while (JOptionPane.showConfirmDialog(this, form, id == null ? "Report facility problem" : "Update " + id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                FacilityProblem saved = service.saveProblem(id, location.getText(), String.valueOf(category.getSelectedItem()), description.getText());
                reload(); info(saved.getId() + " saved."); return;
            } catch (ValidationException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Check problem details", JOptionPane.WARNING_MESSAGE); }
        }
    }
}
