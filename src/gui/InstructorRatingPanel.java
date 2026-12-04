package gui;

import model.AttendanceRecord;
import model.Booking;
import model.ClassSession;
import model.Rating;
import model.Role;
import model.User;

import repository.AttendanceRepository;
import repository.BookingRepository;
import repository.ClassRepository;
import repository.RatingRepository;
import repository.UserRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Allows Students to rate attended, completed classes and review their feedback. */
public class InstructorRatingPanel extends JPanel {

    private static final Color TEXT = StudentTheme.TEXT;
    private static final Color MUTED = StudentTheme.MUTED;
    private static final Color LINE = StudentTheme.BORDER;
    private static final Font BODY_FONT = StudentTheme.BODY;
    private static final Color STAR_GOLD = new Color(0x986600);
    private static final String[] SCORE_NAMES = {
        "Poor", "Below Average", "Average", "Good", "Excellent"
    };

    private final User student;

    private final AttendanceRepository attendanceRepository =
            new AttendanceRepository();
    private final BookingRepository bookingRepository =
            new BookingRepository();
    private final ClassRepository classRepository =
            new ClassRepository();
    private final RatingRepository ratingRepository =
            new RatingRepository();
    private final UserRepository userRepository =
            new UserRepository();

    private final JComboBox<String> instructorBox = new JComboBox<>();
    private final JComboBox<String> bookingBox = new JComboBox<>();
    private final JToggleButton[] scoreButtons = new JToggleButton[5];
    private final JLabel scoreMeaning = new JLabel();
    private int selectedScore = 1;

    private final JTextArea commentArea = new JTextArea(4, 18);
    private final JLabel averageLabel = new JLabel("Select an instructor");
    private final JLabel ratingsGivenLabel = new JLabel("0");
    private final JLabel averageGivenLabel = new JLabel("–");
    private final List<Booking> eligibleBookings = new ArrayList<>();

    private final DefaultTableModel ratingsModel =
            new DefaultTableModel(
                    new String[]{"Class", "Instructor", "Score", "Comment"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTable ratingsTable = new JTable(ratingsModel);

    public InstructorRatingPanel(User student) {
        this.student = student;

        setLayout(new BorderLayout(12, 12));
        setBackground(StudentTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        buildInterface();
        StudentTheme.styleTable(ratingsTable);
        ratingsTable.getColumnModel().getColumn(2).setCellRenderer(new ScoreRenderer());
        refreshData();

        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentShown(java.awt.event.ComponentEvent e) {
                refreshData();
            }
        });
    }

    private void buildInterface() {
        JPanel topPanel = new JPanel(new BorderLayout(0, 16));
        topPanel.setOpaque(false);

        topPanel.add(StudentTheme.pageHeader("Instructor Ratings",
                "Rate instructors after attending a class and review your feedback"),
                BorderLayout.NORTH);
        topPanel.add(createRatingSummaryPanel(), BorderLayout.CENTER);

        JPanel instructorPanel = new JPanel(new BorderLayout(16, 0));
        styleCard(instructorPanel);

        JPanel selector = new JPanel(new BorderLayout(0, 6));
        selector.setOpaque(false);
        selector.add(fieldLabel("View instructor"), BorderLayout.NORTH);

        instructorBox.setFont(BODY_FONT);
        instructorBox.setBackground(Color.WHITE);
        instructorBox.setPreferredSize(new Dimension(390, 34));
        selector.add(instructorBox, BorderLayout.CENTER);
        instructorPanel.add(selector, BorderLayout.CENTER);

        JPanel averagePanel = new JPanel(new BorderLayout(0, 6));
        averagePanel.setBackground(StudentTheme.BACKGROUND);
        averagePanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        averagePanel.setPreferredSize(new Dimension(303, 60));

        JLabel averageTitle = fieldLabel("Instructor average rating");
        averageLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        averageLabel.setForeground(StudentTheme.NAVY);
        averagePanel.add(averageTitle, BorderLayout.NORTH);
        averagePanel.add(averageLabel, BorderLayout.CENTER);
        instructorPanel.add(averagePanel, BorderLayout.EAST);

        topPanel.add(instructorPanel, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new BorderLayout(16, 0));
        contentPanel.setOpaque(false);

        JPanel historyPanel = new JPanel(new BorderLayout(0, 8));
        styleCard(historyPanel);
        JPanel historyHeading = new JPanel(new BorderLayout());
        historyHeading.setOpaque(false);
        historyHeading.add(sectionHeading("Ratings I Have Given"), BorderLayout.WEST);
        JLabel count = fieldLabel("Records shown: 0");
        historyHeading.add(count, BorderLayout.EAST);
        ratingsModel.addTableModelListener(e ->
                count.setText("Records shown: " + ratingsModel.getRowCount()));
        historyPanel.add(historyHeading, BorderLayout.NORTH);

        ratingsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ratingsTable.setFillsViewportHeight(true);
        ratingsTable.getTableHeader().setReorderingAllowed(false);
        ratingsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        ratingsTable.getColumnModel().getColumn(3).setPreferredWidth(250);
        historyPanel.add(tableScroll(ratingsTable), BorderLayout.CENTER);
        contentPanel.add(historyPanel, BorderLayout.CENTER);

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setPreferredSize(new Dimension(340, 420));
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(16, 14, 16, 14)));

        JLabel formTitle = sectionHeading("Rate an Instructor");
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(formTitle);

        formPanel.add(Box.createVerticalStrut(8));
        JLabel hint = fieldLabel("Choose an attended class, then select a star.");
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(hint);
        formPanel.add(Box.createVerticalStrut(16));

        addFormLabel(formPanel, "Attended Class");
        bookingBox.setFont(BODY_FONT);
        bookingBox.setBackground(Color.WHITE);
        bookingBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        bookingBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookingBox.setToolTipText("Choose a completed class with PRESENT or LATE attendance");
        formPanel.add(bookingBox);

        formPanel.add(Box.createVerticalStrut(16));
        addFormLabel(formPanel, "Score (1 - 5)");
        formPanel.add(createStarSelector());

        formPanel.add(Box.createVerticalStrut(16));
        addFormLabel(formPanel, "Comment (Optional, max 200 characters)");
        commentArea.setFont(BODY_FONT);
        commentArea.setForeground(TEXT);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        commentArea.setMargin(new Insets(7, 9, 7, 9));

        JScrollPane commentScrollPane = new JScrollPane(commentArea);
        commentScrollPane.setBorder(BorderFactory.createLineBorder(LINE));
        commentScrollPane.setPreferredSize(new Dimension(270, 100));
        commentScrollPane.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        commentScrollPane.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(commentScrollPane);

        formPanel.add(Box.createVerticalStrut(18));
        JButton submitButton = StudentTheme.primaryButton("Submit Rating");
        JButton clearButton = StudentTheme.secondaryButton("Clear");

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        actions.add(submitButton);
        actions.add(clearButton);
        formPanel.add(actions);

        formPanel.add(Box.createVerticalGlue());
        // Scroll the form on smaller windows instead of clipping controls.
        JScrollPane formScroll = new JScrollPane(formPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.setPreferredSize(new Dimension(350, 0));
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        contentPanel.add(formScroll, BorderLayout.EAST);
        add(contentPanel, BorderLayout.CENTER);

        instructorBox.addActionListener(e -> updateInstructorAverage());
        submitButton.addActionListener(e -> submitRating());
        clearButton.addActionListener(e -> {
            setSelectedScore(1);
            commentArea.setText("");
        });
    }

    /** Five keyboard-accessible choices share one rating value. */
    private JPanel createStarSelector() {
        JPanel panel = new JPanel(new BorderLayout(0, 7));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setOpaque(false);
        JPanel stars = new JPanel(new GridLayout(1, 5, 5, 0));
        stars.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < scoreButtons.length; i++) {
            final int score = i + 1;
            JToggleButton button = new StarButton();
            button.setFont(new Font("SansSerif", Font.PLAIN, 23));
            button.setMargin(new Insets(3, 1, 3, 1));
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.setToolTipText(score + "/5 - " + SCORE_NAMES[i]);
            button.getAccessibleContext().setAccessibleName(button.getToolTipText());
            button.addActionListener(e -> setSelectedScore(score));
            group.add(button);
            scoreButtons[i] = button;
            stars.add(button);
        }
        scoreMeaning.setFont(BODY_FONT.deriveFont(Font.BOLD));
        scoreMeaning.setForeground(StudentTheme.NAVY);
        panel.add(stars, BorderLayout.CENTER);
        panel.add(scoreMeaning, BorderLayout.SOUTH);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 79));
        setSelectedScore(selectedScore);
        return panel;
    }

    /** Paint flat, rounded stars independently of the platform look-and-feel. */
    private static final class StarButton extends JToggleButton {
        StarButton() {
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setRolloverEnabled(true);
            setBorder(BorderFactory.createEmptyBorder(3, 1, 3, 1));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth() - 1;
                int h = getHeight() - 1;
                if (w < 1 || h < 1) return;

                boolean active = isEnabled();
                boolean highlighted = active && (isSelected()
                        || getModel().isRollover() || getModel().isPressed());
                g.setColor(!active ? StudentTheme.BACKGROUND
                        : highlighted ? StudentTheme.TINT : Color.WHITE);
                g.fillRoundRect(0, 0, w, h, 10, 10);
                g.setColor(active && (isSelected() || hasFocus())
                        ? StudentTheme.NAVY : StudentTheme.BORDER);
                g.drawRoundRect(0, 0, w, h, 10, 10);

                g.setFont(getFont());
                g.setColor(active ? getForeground() : StudentTheme.MUTED);
                FontMetrics fm = g.getFontMetrics();
                String label = getText();
                if (label != null) {
                    g.drawString(label, (getWidth() - fm.stringWidth(label)) / 2,
                            (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                }
                // Preserve a visible keyboard focus indicator.
                if (active && hasFocus() && w > 8 && h > 8) {
                    g.setColor(StudentTheme.NAVY);
                    g.drawRoundRect(3, 3, w - 6, h - 6, 7, 7);
                }
            } finally {
                g.dispose();
            }
        }
    }

    /** Update the star display and the score used by the existing submit workflow. */
    private void setSelectedScore(int score) {
        selectedScore = score;
        for (int i = 0; i < scoreButtons.length; i++) {
            JToggleButton button = scoreButtons[i];
            button.setText(i < score ? "★" : "☆");
            button.setForeground(i < score ? STAR_GOLD : StudentTheme.MUTED);
            button.setSelected(i + 1 == score);
        }
        scoreMeaning.setText(score + " / 5 - " + SCORE_NAMES[score - 1]);
    }

    private JPanel createRatingSummaryPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 9));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        styleCard(panel);

        panel.add(sectionHeading("Your Rating Summary"), BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 2, 9, 0));
        cards.setOpaque(false);
        cards.add(createSummaryCard("Ratings Given", ratingsGivenLabel));
        cards.add(createSummaryCard("Average Given", averageGivenLabel));
        panel.add(cards, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 98));
        return panel;
    }

    private JPanel createSummaryCard(String title, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(0, 7));
        card.setBackground(StudentTheme.BACKGROUND);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(10, 9, 10, 9)));
        card.add(fieldLabel(title), BorderLayout.NORTH);
        value.setFont(BODY_FONT.deriveFont(Font.BOLD, 21f));
        value.setForeground(StudentTheme.NAVY);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private static void addFormLabel(JPanel panel, String text) {
        JLabel label = fieldLabel(text);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(label);
        panel.add(Box.createVerticalStrut(6));
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        label.setForeground(MUTED);
        return label;
    }

    private static JLabel sectionHeading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 15));
        label.setForeground(StudentTheme.NAVY);
        return label;
    }

    private static JScrollPane tableScroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    private static void styleCard(JPanel panel) {
        panel.setBackground(Color.WHITE);
        panel.setBorder(AdminTheme.cardBorder());
    }

    /** Render saved scores as stars without changing the underlying numeric values. */
    private static final class ScoreRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBackground(selected ? StudentTheme.TINT
                    : row % 2 == 0 ? Color.WHITE : StudentTheme.BACKGROUND);
            setForeground(STAR_GOLD);
            setFont(BODY_FONT.deriveFont(Font.BOLD, 13f));
            setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
            if (value instanceof Number) {
                int score = ((Number) value).intValue();
                if (score >= 1 && score <= 5) {
                    setText("★".repeat(score) + "☆".repeat(5 - score) + "  " + score + "/5");
                }
            }
            return this;
        }
    }

    private void refreshData() {
        refreshInstructors();
        refreshRatingHistory();
        refreshEligibleBookings();
    }

    private void refreshInstructors() {

        instructorBox.removeAllItems();
        instructorBox.addItem("Select Instructor");

        for (User user : userRepository.findAll()) {

            if (Role.INSTRUCTOR.equals(user.getRole())) {
                instructorBox.addItem(
                        user.getId() + " - " + user.getFullName()
                );
            }
        }

        updateInstructorAverage();
    }

    private void updateInstructorAverage() {

        Object selected = instructorBox.getSelectedItem();

        if (selected == null
                || selected.toString().equals("Select Instructor")) {

            averageLabel.setText("Select an instructor");
            return;
        }

        String instructorId =
                selected.toString().split(" - ", 2)[0];

        int total = 0;
        int count = 0;

        for (Rating rating : ratingRepository.findAll()) {

            if (rating.getInstructorId().equals(instructorId)) {
                total += rating.getScore();
                count++;
            }
        }

        if (count == 0) {
            averageLabel.setText("No ratings yet");
        } else {
            averageLabel.setText(String.format(
                    "Overall: %.1f / 5 (%d ratings)",
                    (double) total / count, count
            ));
        }
    }

    private void refreshRatingHistory() {

        ratingsModel.setRowCount(0);
        int ratingCount = 0;
        int ratingTotal = 0;

        for (Rating rating : ratingRepository.findAll()) {

            if (!rating.getStudentId().equals(student.getId())) {
                continue;
            }

            Booking booking = bookingRepository.findById(
                    rating.getBookingId());

            ClassSession session = booking == null
                    ? null
                    : classRepository.findById(booking.getClassId());

            String className = session == null
                    ? "Unavailable"
                    : session.getDiscipline();

            ratingsModel.addRow(new Object[]{
                className,
                userRepository.nameOf(rating.getInstructorId()),
                rating.getScore(),
                rating.getComment()
            });
            ratingCount++;
            ratingTotal += rating.getScore();
        }

        ratingsGivenLabel.setText(String.valueOf(ratingCount));
        averageGivenLabel.setText(ratingCount == 0
                ? "–"
                : String.format("%.1f / 5", (double) ratingTotal / ratingCount));
    }

    private void refreshEligibleBookings() {

        eligibleBookings.clear();
        bookingBox.removeAllItems();

        for (Booking booking : bookingRepository.findAll()) {

            if (!booking.getStudentId().equals(student.getId())
                    || !booking.isBooked()) {
                continue;
            }

            if (ratingRepository.hasRatedBooking(booking.getId())) {
                continue;
            }

            AttendanceRecord attendance =
                    attendanceRepository.findByBooking(booking.getId());

            ClassSession session =
                    classRepository.findById(booking.getClassId());

            if (!isEligibleForRating(booking, attendance, session)) {
                continue;
            }

            eligibleBookings.add(booking);

            bookingBox.addItem(
                    booking.getId() + " - "
                    + session.getDiscipline()
                    + " (" + session.getDate() + ")"
            );

        }
    }

    private void submitRating() {

        int selectedIndex = bookingBox.getSelectedIndex();

        if (selectedIndex < 0
                || selectedIndex >= eligibleBookings.size()) {

            JOptionPane.showMessageDialog(this,
                    "No attended classes available to rate.");
            return;
        }

        Booking selectedBooking = eligibleBookings.get(selectedIndex);

        // Retrieve the latest booking information.
        Booking booking = bookingRepository.findById(
                selectedBooking.getId());

        AttendanceRecord attendance = booking == null
                ? null
                : attendanceRepository.findByBooking(booking.getId());

        ClassSession session = booking == null
                ? null
                : classRepository.findById(booking.getClassId());

        if (!isEligibleForRating(booking, attendance, session)
                || ratingRepository.hasRatedBooking(selectedBooking.getId())) {

            JOptionPane.showMessageDialog(this,
                    "This booking is not eligible for rating.");

            refreshData();
            return;
        }

        int score = selectedScore;

        String comment = commentArea.getText().trim();

        if (comment.contains("|")
                || comment.contains("\n")
                || comment.contains("\r")) {

            JOptionPane.showMessageDialog(this,
                    "Please use a single-line comment without | characters.");
            return;
        }

        if (comment.length() > 200) {
            JOptionPane.showMessageDialog(this,
                    "Comment must not exceed 200 characters.");
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Submit a rating of " + score
                + "/5 for "
                + userRepository.nameOf(session.getInstructorId())
                + "?",
                "Confirm Rating",
                JOptionPane.YES_NO_OPTION
        );

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        Rating rating = new Rating(
                ratingRepository.nextId("RAT"),
                booking.getId(),
                student.getId(),
                session.getInstructorId(),
                score,
                comment,
                LocalDate.now().toString()
        );

        try {
            ratingRepository.add(rating);

            commentArea.setText("");
            refreshData();

            JOptionPane.showMessageDialog(this,
                    "Instructor rating submitted successfully!");

        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to save rating: " + ex.getMessage(),
                    "Rating Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private boolean isEligibleForRating(
            Booking booking,
            AttendanceRecord attendance,
            ClassSession session) {

        if (booking == null || attendance == null || session == null) {
            return false;
        }

        // Only the logged-in Student's active, paid bookings are eligible.
        if (!booking.getStudentId().equals(student.getId())
                || !booking.canAttend()) {
            return false;
        }

        // Attendance must match the booking, class and student.
        if (!attendance.getBookingId().equals(booking.getId())
                || !attendance.getStudentId().equals(student.getId())
                || !attendance.getClassId().equals(session.getId())
                || !booking.getClassId().equals(session.getId())) {
            return false;
        }

        if (session.isCancelled()) {
            return false;
        }

        // Only students marked PRESENT or LATE can rate.
        String status = attendance.getStatus();

        if (!"PRESENT".equals(status) && !"LATE".equals(status)) {
            return false;
        }

        // The class must have finished before it can be rated.
        try {
            LocalDateTime classEnd = LocalDateTime.of(
                    LocalDate.parse(session.getDate()),
                    LocalTime.parse(session.getEndTime())
            );

            return !classEnd.isAfter(LocalDateTime.now());

        } catch (RuntimeException ex) {
            return false;
        }
    }
}