package service;

/**
 * Everything printed on one payment receipt, already joined from
 * payments.txt, bookings.txt, classes.txt and users.txt by PaymentService.
 * ENCAPSULATION: read-only once built (private final fields, getters only).
 */
public class PaymentReceipt {
    private final String paymentId, paidAt, method, status;
    private final double amount;
    private final String studentId, studentName, studentEmail;
    private final String bookingId, bookedAt;
    private final String classId, discipline, classDate, startTime, endTime, room, instructorName;

    public PaymentReceipt(String paymentId, String paidAt, String method, String status, double amount,
                          String studentId, String studentName, String studentEmail,
                          String bookingId, String bookedAt,
                          String classId, String discipline, String classDate, String startTime,
                          String endTime, String room, String instructorName) {
        this.paymentId = paymentId;
        this.paidAt = paidAt;
        this.method = method;
        this.status = status;
        this.amount = amount;
        this.studentId = studentId;
        this.studentName = studentName;
        this.studentEmail = studentEmail;
        this.bookingId = bookingId;
        this.bookedAt = bookedAt;
        this.classId = classId;
        this.discipline = discipline;
        this.classDate = classDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.room = room;
        this.instructorName = instructorName;
    }

    public String getPaymentId() { return paymentId; }
    public String getPaidAt() { return paidAt; }
    public String getMethod() { return method; }
    public String getStatus() { return status; }
    public double getAmount() { return amount; }
    public String getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public String getStudentEmail() { return studentEmail; }
    public String getBookingId() { return bookingId; }
    public String getBookedAt() { return bookedAt; }
    public String getClassId() { return classId; }
    public String getDiscipline() { return discipline; }
    public String getClassDate() { return classDate; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getRoom() { return room; }
    public String getInstructorName() { return instructorName; }

    /** e.g. "Ringgit Malaysia Forty and Fifty Sen Only". */
    public String getAmountInWords() { return inWords(amount); }

    // ---------- amount in words ----------

    private static final String[] ONES = {"Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven",
            "Eight", "Nine", "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
            "Seventeen", "Eighteen", "Nineteen"};
    private static final String[] TENS = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy",
            "Eighty", "Ninety"};

    /** Writes an RM amount in words, as on a Malaysian receipt. Supports up to RM 999,999.99. */
    public static String inWords(double amount) {
        long cents = Math.round(amount * 100);
        long ringgit = cents / 100;
        int sen = (int) (cents % 100);
        StringBuilder sb = new StringBuilder("Ringgit Malaysia ").append(words(ringgit));
        if (sen > 0) sb.append(" and ").append(words(sen)).append(" Sen");
        return sb.append(" Only").toString();
    }

    /** 0 to 999,999 in words, e.g. 1250 -> "One Thousand Two Hundred Fifty". */
    static String words(long n) {
        if (n < 20) return ONES[(int) n];
        if (n < 100) return TENS[(int) (n / 10)] + (n % 10 == 0 ? "" : " " + ONES[(int) (n % 10)]);
        if (n < 1000) return ONES[(int) (n / 100)] + " Hundred" + (n % 100 == 0 ? "" : " " + words(n % 100));
        return words(n / 1000) + " Thousand" + (n % 1000 == 0 ? "" : " " + words(n % 1000));
    }
}
