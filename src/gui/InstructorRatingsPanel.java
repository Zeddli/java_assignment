package gui;

import java.util.Locale;
import model.*;
import repository.UserRepository;

public class InstructorRatingsPanel extends InstructorPanel {
    public InstructorRatingsPanel(User user) {
        super(user, "View Instructor Rating", "Rating ID", "Student ID", "Student name", "Class ID", "Score (1-5)", "Comment", "Rated at");
        table.getColumnModel().getColumn(5).setPreferredWidth(280);
        reload();
    }
    @Override protected void loadRows() {
        UserRepository users = new UserRepository(); int total = 0, count = 0;
        for (InstructorRating r : service.ratings()) {
            String name = users.nameOf(r.getStudentId());
            if (!matches(r.getId(), r.getStudentId(), name, r.getClassId(), r.getScore(), r.getComment(), r.getRatedAt())) continue;
            table.addRow(r.getId(), r.getStudentId(), name, r.getClassId(), r.getScore(), r.getComment(), r.getRatedAt());
            total += r.getScore(); count++;
        }
        info(count == 0 ? "No ratings found. Ratings appear when students submit them."
                : String.format(Locale.ROOT, "%d ratings shown | Average score: %.2f / 5", count, (double) total / count));
    }
}
