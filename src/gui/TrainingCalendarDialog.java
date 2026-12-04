package gui;

import model.Booking;
import model.ClassSession;
import model.User;
import repository.BookingRepository;
import repository.ClassRepository;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Displays the Student's active training bookings by date. */
public class TrainingCalendarDialog extends JDialog {

    private final User student;
    private final BookingRepository bookingRepository =
            new BookingRepository();
    private final ClassRepository classRepository =
            new ClassRepository();

    private YearMonth displayedMonth = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();

    private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
    private final JPanel calendarGrid = new JPanel(new GridLayout(7, 7, 5, 5));
    private final JTextArea detailsArea = new JTextArea();
    private final JLabel detailsHeading = new JLabel();

    private final Map<LocalDate, List<ClassSession>> scheduledClasses =
            new HashMap<>();

    public TrainingCalendarDialog(Window owner, User student) {
        super(owner, "My Training Calendar",
                Dialog.ModalityType.APPLICATION_MODAL);

        this.student = student;

        setSize(960, 650);
        setMinimumSize(new Dimension(780, 540));
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        buildInterface();
        loadBookings();
        refreshCalendar();
    }

    private void buildInterface() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(StudentTheme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        setContentPane(root);
        root.add(StudentTheme.pageHeader("My Training Calendar",
                "Explore your booked training sessions by date"), BorderLayout.NORTH);

        JPanel calendar = card(new BorderLayout(0, 10));
        JPanel navigation = new JPanel(new BorderLayout(8, 0));
        navigation.setOpaque(false);
        JButton previousButton = StudentTheme.secondaryButton("< Previous");
        JButton nextButton = StudentTheme.secondaryButton("Next >");
        JButton todayButton = StudentTheme.secondaryButton("Today");
        monthLabel.setFont(StudentTheme.BODY.deriveFont(Font.BOLD, 19f));
        monthLabel.setForeground(StudentTheme.NAVY);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        right.setOpaque(false);
        right.add(todayButton);
        right.add(nextButton);
        navigation.add(previousButton, BorderLayout.WEST);
        navigation.add(monthLabel, BorderLayout.CENTER);
        navigation.add(right, BorderLayout.EAST);
        calendar.add(navigation, BorderLayout.NORTH);
        calendarGrid.setOpaque(false);
        calendar.add(calendarGrid, BorderLayout.CENTER);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        legend.setOpaque(false);
        legend.add(legendItem("Selected date", StudentTheme.NAVY));
        legend.add(legendItem("Booked sessions", StudentTheme.HOVER));
        legend.add(legendItem("Today (outline)", StudentTheme.MUTED));
        calendar.add(legend, BorderLayout.SOUTH);
        root.add(calendar, BorderLayout.CENTER);

        JPanel details = card(new BorderLayout(0, 12));
        details.setPreferredSize(new Dimension(252, 0));
        JPanel detailTitle = new JPanel(new GridLayout(2, 1, 0, 6));
        detailTitle.setOpaque(false);
        JLabel title = new JLabel("Training Details");
        title.setFont(StudentTheme.BODY.deriveFont(Font.BOLD, 16f));
        title.setForeground(StudentTheme.NAVY);
        detailsHeading.setFont(StudentTheme.BODY.deriveFont(Font.BOLD));
        detailsHeading.setForeground(StudentTheme.MUTED);
        detailTitle.add(title);
        detailTitle.add(detailsHeading);
        details.add(detailTitle, BorderLayout.NORTH);
        detailsArea.setEditable(false);
        detailsArea.setFont(StudentTheme.BODY);
        detailsArea.setForeground(StudentTheme.TEXT);
        detailsArea.setBackground(StudentTheme.BACKGROUND);
        detailsArea.setMargin(new Insets(12, 12, 12, 12));
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(detailsArea);
        scroll.setBorder(BorderFactory.createLineBorder(StudentTheme.BORDER));
        details.add(scroll, BorderLayout.CENTER);
        JButton close = StudentTheme.secondaryButton("Close");
        close.addActionListener(e -> dispose());
        details.add(close, BorderLayout.SOUTH);
        root.add(details, BorderLayout.EAST);

        previousButton.addActionListener(e -> changeMonth(-1));
        nextButton.addActionListener(e -> changeMonth(1));
        todayButton.addActionListener(e -> {
            selectedDate = LocalDate.now();
            displayedMonth = YearMonth.from(selectedDate);
            refreshCalendar();
        });
    }

    private static JPanel card(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(StudentTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        return panel;
    }

    private static JLabel legendItem(String text, Color color) {
        JLabel label = new JLabel("\u25cf  " + text);
        label.setFont(StudentTheme.BODY.deriveFont(11f));
        label.setForeground(color);
        return label;
    }

    private void changeMonth(int amount) {
        displayedMonth = displayedMonth.plusMonths(amount);
        selectedDate = displayedMonth.equals(YearMonth.now())
                ? LocalDate.now() : displayedMonth.atDay(1);
        refreshCalendar();
    }

    private void loadBookings() {

        scheduledClasses.clear();

        for (Booking booking : bookingRepository.findAll()) {

            if (!booking.getStudentId().equals(student.getId())) {
                continue;
            }

            // Cancelled bookings are retained in history, not in the calendar.
            if (!booking.isBooked()) {
                continue;
            }

            ClassSession session =
                    classRepository.findById(booking.getClassId());

            if (session == null || session.isCancelled()) {
                continue;
            }

            try {
                LocalDate date = LocalDate.parse(session.getDate());

                scheduledClasses
                        .computeIfAbsent(date, k -> new ArrayList<>())
                        .add(session);

            } catch (RuntimeException ex) {
                // Skip records containing invalid dates.
            }
        }
    }

    private void refreshCalendar() {
        calendarGrid.removeAll();
        monthLabel.setText(displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        String[] weekdays = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        for (String day : weekdays) {
            JLabel header = new JLabel(day, SwingConstants.CENTER);
            header.setFont(StudentTheme.BODY.deriveFont(Font.BOLD));
            header.setForeground(StudentTheme.NAVY);
            calendarGrid.add(header);
        }
        int startingDay = displayedMonth.atDay(1).getDayOfWeek().getValue();
        for (int i = 1; i < startingDay; i++) {
            calendarGrid.add(new JLabel());
        }
        for (int day = 1; day <= displayedMonth.lengthOfMonth(); day++) {
            LocalDate date = displayedMonth.atDay(day);
            List<ClassSession> sessions = scheduledClasses.get(date);
            int count = sessions == null ? 0 : sessions.size();
            DateButton button = new DateButton(date, count);
            button.addActionListener(e -> {
                selectedDate = date;
                // Keep the existing button instances so keyboard focus is not lost.
                calendarGrid.repaint();
                showDayDetails(date);
            });
            calendarGrid.add(button);
        }
        // Use a stable six-week grid so the calendar does not jump between months.
        while (calendarGrid.getComponentCount() < 49) {
            calendarGrid.add(new JLabel());
        }
        showDayDetails(selectedDate);
        calendarGrid.revalidate();
        calendarGrid.repaint();
    }

    /** Paint date cells consistently across Windows and other Swing look-and-feels. */
    private final class DateButton extends JButton {
        private final LocalDate date;
        private final int count;

        DateButton(LocalDate date, int count) {
            super(String.valueOf(date.getDayOfMonth()));
            this.date = date;
            this.count = count;
            setFont(StudentTheme.BODY.deriveFont(Font.BOLD, 15f));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            String description = date + ": " + count + " booked session(s)";
            setToolTipText(description);
            getAccessibleContext().setAccessibleName(description);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth() - 2, h = getHeight() - 2;
                boolean selected = date.equals(selectedDate);
                boolean today = date.equals(LocalDate.now());
                g.setColor(selected ? StudentTheme.NAVY :
                        getModel().isRollover() || count > 0 ? StudentTheme.TINT : Color.WHITE);
                g.fillRoundRect(1, 1, w, h, 10, 10);
                g.setColor(today ? StudentTheme.HOVER : StudentTheme.BORDER);
                g.setStroke(new BasicStroke(today ? 2f : 1f));
                g.drawRoundRect(1, 1, w, h, 10, 10);
                if (hasFocus()) {
                    g.setStroke(new BasicStroke(1.5f));
                    g.setColor(selected ? Color.WHITE : StudentTheme.NAVY);
                    g.drawRoundRect(4, 4, w - 6, h - 6, 7, 7);
                }
                g.setColor(selected ? Color.WHITE : StudentTheme.NAVY);
                g.setFont(getFont());
                FontMetrics fm = g.getFontMetrics();
                String day = getText();
                int baseline = count > 0 && h >= 40 ? 20 : (h - fm.getHeight()) / 2 + fm.getAscent();
                g.drawString(day, (w - fm.stringWidth(day)) / 2 + 1, baseline);
                if (count > 0) {
                    g.setColor(selected ? Color.WHITE : StudentTheme.HOVER);
                    if (h >= 40) {
                        g.setFont(StudentTheme.BODY.deriveFont(10f));
                        String label = count + (count == 1 ? " session" : " sessions");
                        FontMetrics small = g.getFontMetrics();
                        if (small.stringWidth(label) > w - 8) label = String.valueOf(count);
                        g.drawString(label, (w - small.stringWidth(label)) / 2 + 1, h - 8);
                    } else {
                        g.fillOval(w / 2 - 2, h - 6, 5, 5);
                    }
                }
            } finally {
                g.dispose();
            }
        }
    }

    private void showDayDetails(LocalDate date) {

        detailsHeading.setText(date.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")));
        List<ClassSession> sessions = scheduledClasses.get(date);

        if (sessions == null || sessions.isEmpty()) {
            detailsArea.setText(
                    "No training sessions booked for this date.");
            return;
        }

        StringBuilder details = new StringBuilder();
        details.append(sessions.size()).append(sessions.size() == 1
                ? " booked session\n\n" : " booked sessions\n\n");

        for (ClassSession session : sessions) {

            details.append("Class: ")
                    .append(session.getDiscipline()).append("\n");

            details.append("Time: ")
                    .append(session.getStartTime())
                    .append(" - ")
                    .append(session.getEndTime()).append("\n");

            details.append("Room: ")
                    .append(session.getRoom()).append("\n");

            details.append("Instructor ID: ")
                    .append(session.getInstructorId()).append("\n\n");
        }

        detailsArea.setText(details.toString());
        detailsArea.setCaretPosition(0);
    }
}