package gui;

import model.AttendanceRecord;
import model.Booking;
import model.ClassSession;
import model.User;
import repository.AttendanceRepository;
import repository.BookingRepository;
import repository.ClassRepository;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Summarises the Student's recorded attendance, upcoming classes and training hours. */
public class TrainingProgressPanel extends JPanel {

    private static final Color TEXT = StudentTheme.TEXT;
    private static final Color MUTED = StudentTheme.MUTED;
    private static final Color BLUE = StudentTheme.NAVY;
    private static final Color BORDER = StudentTheme.BORDER;
    private static final Color PALE = StudentTheme.BACKGROUND;
    private static final Color[] CHART_COLORS = {
        BLUE, new Color(0x32628E), new Color(0x6893B9),
        new Color(0x9FBBD4), new Color(0x527997), new Color(0x7895AC)
    };
    private static final Font BODY = StudentTheme.BODY;
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final User student;
    private final BookingRepository bookingRepository = new BookingRepository();
    private final ClassRepository classRepository = new ClassRepository();
    private final AttendanceRepository attendanceRepository = new AttendanceRepository();

    private final JLabel attendedValue = valueLabel();
    private final JLabel rateValue = valueLabel();
    private final JLabel upcomingValue = valueLabel();
    private final JLabel hoursValue = valueLabel();
    private final BarChart barChart = new BarChart();
    private final AttendancePieChart pieChart = new AttendancePieChart();

    public TrainingProgressPanel(User student) {
        this.student = student;
        setLayout(new BorderLayout());
        setBackground(PALE);
        buildInterface();
        refreshProgress();
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentShown(java.awt.event.ComponentEvent e) {
                refreshProgress();
            }
        });
    }

    private void buildInterface() {
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(PALE);
        page.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        page.add(StudentTheme.pageHeader("My Training Progress",
                "Your attendance and training activity at a glance"), BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(0, 18));
        main.setOpaque(false);

        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.add(statCard("Classes Attended", attendedValue, "Completed sessions", 0));
        cards.add(statCard("Attendance Rate", rateValue, "Recorded attendance", 1));
        cards.add(statCard("Upcoming Classes", upcomingValue, "Paid future sessions", 2));
        cards.add(statCard("Training Hours", hoursValue, "Total time attended", 3));
        main.add(cards, BorderLayout.NORTH);

        JPanel charts = new JPanel(new GridLayout(1, 2, 16, 0));
        charts.setOpaque(false);
        charts.add(chartCard("Classes Attended by Discipline", barChart));
        charts.add(chartCard("Attendance Breakdown", pieChart));
        main.add(charts, BorderLayout.CENTER);
        main.setPreferredSize(new Dimension(850, 440));

        JScrollPane scroll = new JScrollPane(main);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(PALE);
        page.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JLabel note = new JLabel("Attendance counts PRESENT and LATE; unrecorded sessions are excluded.");
        note.setForeground(MUTED);
        note.setFont(new Font("SansSerif", Font.PLAIN, 12));
        footer.add(note, BorderLayout.WEST);
        page.add(footer, BorderLayout.SOUTH);
        add(page, BorderLayout.CENTER);
    }

    private static JLabel valueLabel() {
        JLabel label = new JLabel("—");
        label.setFont(new Font("SansSerif", Font.BOLD, 30));
        label.setForeground(BLUE);
        return label;
    }

    private static JPanel statCard(String title, JLabel value, String detail, int iconType) {
        JPanel card = new JPanel(new BorderLayout(0, 9));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(15, 14, 15, 14)));
        JPanel heading = new JPanel(new BorderLayout(6, 0));
        heading.setOpaque(false);
        JLabel name = new JLabel(title);
        name.setFont(BODY.deriveFont(12f));
        name.setForeground(MUTED);
        heading.add(name, BorderLayout.CENTER);
        heading.add(new JLabel(new StatIcon(iconType)), BorderLayout.EAST);
        JLabel caption = new JLabel(detail);
        caption.setFont(BODY.deriveFont(11f));
        caption.setForeground(MUTED);
        card.add(heading, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(caption, BorderLayout.SOUTH);
        return card;
    }

    /** Small vector icons stay sharp without extra image resources. */
    private static final class StatIcon implements Icon {
        private final int type;
        StatIcon(int type) { this.type = type; }
        public int getIconWidth() { return 32; }
        public int getIconHeight() { return 32; }
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(StudentTheme.TINT);
                g.fillRoundRect(0, 0, 32, 32, 10, 10);
                g.setColor(BLUE);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (type) {
                    case 0:
                        g.drawOval(7, 7, 18, 18);
                        g.drawPolyline(new int[]{11, 15, 21}, new int[]{16, 20, 12}, 3);
                        break;
                    case 1:
                        g.drawArc(7, 7, 18, 18, 0, 360);
                        g.setStroke(new BasicStroke(3f));
                        g.drawArc(7, 7, 18, 18, 90, -270);
                        break;
                    case 2:
                        g.drawRoundRect(7, 9, 18, 16, 3, 3);
                        g.drawLine(7, 14, 25, 14);
                        g.drawLine(12, 6, 12, 11);
                        g.drawLine(20, 6, 20, 11);
                        break;
                    default:
                        g.drawOval(7, 7, 18, 18);
                        g.drawLine(16, 16, 16, 10);
                        g.drawLine(16, 16, 21, 19);
                }
            } finally {
                g.dispose();
            }
        }
    }

    private static JPanel chartCard(String title, JComponent chart) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(15, 14, 15, 14)));
        JLabel name = new JLabel(title);
        name.setFont(new Font("SansSerif", Font.BOLD, 15));
        name.setForeground(BLUE);
        chart.setPreferredSize(new Dimension(385, 305));
        card.add(name, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private void refreshProgress() {
        Map<String, Booking> studentBookings = new HashMap<>();
        Map<String, ClassSession> sessions = new HashMap<>();
        for (ClassSession session : classRepository.findAll()) {
            sessions.put(session.getId(), session);
        }
        // Only active, paid future bookings count towards upcoming sessions.
        int upcoming = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Booking booking : bookingRepository.findAll()) {
            if (!student.getId().equals(booking.getStudentId())) continue;
            studentBookings.put(booking.getId(), booking);
            if (!booking.isBooked()) continue;
            ClassSession session = sessions.get(booking.getClassId());
            if (session == null || session.isCancelled()) continue;
            try {
                LocalDateTime start = LocalDateTime.parse(
                        session.getDate() + " " + session.getStartTime(), DATE_TIME);
                if (start.isAfter(now) && "PAID".equalsIgnoreCase(booking.getPaymentStatus())) upcoming++;
            } catch (RuntimeException ignored) {
                // Invalid class dates are excluded from the upcoming count.
            }
        }

        Map<String, Integer> disciplines = new LinkedHashMap<>();
        disciplines.put("Karate", 0);
        disciplines.put("Judo", 0);
        disciplines.put("Taekwondo", 0);
        disciplines.put("MMA", 0);
        int present = 0;
        int late = 0;
        int absent = 0;
        long minutesAttended = 0;
        // Count each booking at most once, using its linked attendance record.
        Set<String> countedBookings = new HashSet<>();

        for (AttendanceRecord record : attendanceRepository.findAll()) {
            if (!student.getId().equals(record.getStudentId())) continue;
            Booking booking = studentBookings.get(record.getBookingId());
            if (booking == null || !booking.isBooked()
                    || !booking.getClassId().equals(record.getClassId())
                    || !countedBookings.add(booking.getId())) continue;
            ClassSession session = sessions.get(booking.getClassId());
            if (session == null || session.isCancelled()
                    || !"PAID".equalsIgnoreCase(booking.getPaymentStatus())) continue;

            try {
                LocalDateTime end = LocalDateTime.parse(
                        session.getDate() + " " + session.getEndTime(), DATE_TIME);
                if (end.isAfter(now)) continue;
            } catch (RuntimeException ex) {
                continue;
            }

            String status = record.getStatus();
            if ("ABSENT".equalsIgnoreCase(status)) {
                absent++;
                continue;
            }
            if ("PRESENT".equalsIgnoreCase(status)) present++;
            else if ("LATE".equalsIgnoreCase(status)) late++;
            else continue;

            String discipline = session.getDiscipline();
            disciplines.put(discipline, disciplines.getOrDefault(discipline, 0) + 1);
            try {
                LocalDateTime start = LocalDateTime.parse(
                        session.getDate() + " " + session.getStartTime(), DATE_TIME);
                LocalDateTime end = LocalDateTime.parse(
                        session.getDate() + " " + session.getEndTime(), DATE_TIME);
                long minutes = Duration.between(start, end).toMinutes();
                if (minutes > 0) minutesAttended += minutes;
            } catch (RuntimeException ignored) {
                // A malformed session duration must not prevent the summary loading.
            }
        }

        // Exclude unrecorded sessions; both PRESENT and LATE count as attended.
        int recorded = present + late + absent;
        attendedValue.setText(String.valueOf(present + late));
        rateValue.setText(recorded == 0 ? "N/A"
                : String.format("%.1f%%", (present + late) * 100.0 / recorded));
        upcomingValue.setText(String.valueOf(upcoming));
        hoursValue.setText(String.format("%.1f h", minutesAttended / 60.0));
        barChart.setData(disciplines);
        pieChart.setData(present, late, absent);
    }

    private static class BarChart extends JPanel {
        private Map<String, Integer> values = new LinkedHashMap<>();

        BarChart() { setOpaque(false); }

        void setData(Map<String, Integer> data) {
            values = new LinkedHashMap<>(data);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int left = 42, right = 16, top = 20, bottom = 55;
                int usableWidth = Math.max(1, getWidth() - left - right);
                int usableHeight = Math.max(1, getHeight() - top - bottom);
                int maximum = 0;
                for (int count : values.values()) maximum = Math.max(maximum, count);
                if (maximum == 0) {
                    emptyMessage(g, getWidth(), getHeight(), "No attended classes recorded");
                    return;
                }
                // Use a multiple of four so every grid label matches its height.
                int scale = Math.max(4, ((maximum + 3) / 4) * 4);
                g.setFont(new Font("SansSerif", Font.PLAIN, 11));
                for (int tick = 0; tick <= 4; tick++) {
                    int y = top + usableHeight - tick * usableHeight / 4;
                    g.setColor(BORDER);
                    g.drawLine(left, y, left + usableWidth, y);
                    g.setColor(MUTED);
                    g.drawString(String.valueOf(tick * scale / 4), 7, y + 4);
                }
                int slot = usableWidth / Math.max(1, values.size());
                int i = 0;
                for (Map.Entry<String, Integer> entry : values.entrySet()) {
                    int barWidth = Math.max(12, Math.min(64, slot - 22));
                    int x = left + i * slot + (slot - barWidth) / 2;
                    int barHeight = entry.getValue() * usableHeight / scale;
                    int y = top + usableHeight - barHeight;
                    g.setColor(CHART_COLORS[i % CHART_COLORS.length]);
                    if (barHeight > 0) g.fillRoundRect(x, y, barWidth, barHeight, 10, 10);
                    g.setColor(TEXT);
                    String count = String.valueOf(entry.getValue());
                    g.drawString(count, x + (barWidth - g.getFontMetrics().stringWidth(count)) / 2,
                            Math.max(top + 10, y - 5));
                    String name = entry.getKey();
                    if (name.length() > 10) name = name.substring(0, 9) + "…";
                    int tx = left + i * slot + (slot - g.getFontMetrics().stringWidth(name)) / 2;
                    g.drawString(name, tx, top + usableHeight + 19);
                    i++;
                }
            } finally {
                g.dispose();
            }
        }
    }

    private static class AttendancePieChart extends JPanel {
        private int[] values = new int[3];
        private final String[] labels = {"Present", "Late", "Absent"};
        private final Color[] colors = {BLUE, new Color(0xD5A044),
            new Color(0xC56B73)};

        AttendancePieChart() { setOpaque(false); }

        void setData(int present, int late, int absent) {
            values = new int[]{present, late, absent};
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int total = values[0] + values[1] + values[2];
                if (total == 0) {
                    emptyMessage(g, getWidth(), getHeight(), "No attendance records yet");
                    return;
                }
                int diameter = Math.min(260, Math.min(getWidth() - 32, getHeight() - 100));
                if (diameter < 50) return;
                int x = (getWidth() - diameter) / 2;
                int y = Math.max(8, (getHeight() - 66 - diameter) / 2);
                double start = 90;
                // Keep PRESENT, LATE and ABSENT separate in the attendance chart.
                for (int i = 0; i < values.length; i++) {
                    if (values[i] == 0) continue;
                    double angle = values[i] * 360.0 / total;
                    g.setColor(colors[i]);
                    g.fill(new Arc2D.Double(x, y, diameter, diameter,
                            start, -angle, Arc2D.PIE));
                    start -= angle;
                }
                int hole = (int) (diameter * 0.72);
                g.setColor(Color.WHITE);
                g.fillOval(x + (diameter - hole) / 2,
                        y + (diameter - hole) / 2, hole, hole);
                String rate = String.format("%.1f%%", (values[0] + values[1]) * 100.0 / total);
                g.setColor(BLUE);
                g.setFont(BODY.deriveFont(Font.BOLD, Math.min(30f, diameter / 8f)));
                drawCentered(g, rate, getWidth() / 2, y + diameter / 2);
                g.setColor(MUTED);
                g.setFont(BODY.deriveFont(12f));
                drawCentered(g, "Attendance", getWidth() / 2, y + diameter / 2 + 20);
                g.setFont(BODY.deriveFont(12f));
                int lineY = y + diameter + 28;
                int slot = getWidth() / 3;
                for (int i = 0; i < 3; i++) {
                    String label = labels[i] + " (" + values[i] + ")";
                    int legendX = i * slot + Math.max(3,
                            (slot - 17 - g.getFontMetrics().stringWidth(label)) / 2);
                    g.setColor(colors[i]);
                    g.fillRoundRect(legendX, lineY - 10, 11, 11, 3, 3);
                    g.setColor(TEXT);
                    g.drawString(label, legendX + 15, lineY);
                }
            } finally {
                g.dispose();
            }
        }
    }

    private static void drawCentered(Graphics2D g, String text, int centerX, int baseline) {
        g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baseline);
    }

    private static void emptyMessage(Graphics2D g, int width, int height, String message) {
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.setColor(MUTED);
        int textWidth = g.getFontMetrics().stringWidth(message);
        g.drawString(message, Math.max(5, (width - textWidth) / 2), height / 2);
    }
}
