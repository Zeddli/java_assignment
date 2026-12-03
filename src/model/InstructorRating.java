package model;

/** Written by the Student module; read-only in the Instructor module. Scores are 1-5. */
public class InstructorRating implements Storable {
    private final String id, studentId, classId, instructorId, comment, ratedAt;
    private final int score;
    public InstructorRating(String id, String studentId, String classId, String instructorId,
            int score, String comment, String ratedAt) {
        if (score < 1 || score > 5) throw new IllegalArgumentException("Rating must be 1-5.");
        this.id = id; this.studentId = studentId; this.classId = classId; this.instructorId = instructorId;
        this.score = score; this.comment = comment; this.ratedAt = ratedAt;
    }
    public static InstructorRating fromFields(String[] f) {
        return new InstructorRating(f[0], f[1], f[2], f[3], Integer.parseInt(f[4]), f[5], f[6]);
    }
    public String getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getClassId() { return classId; }
    public String getInstructorId() { return instructorId; }
    public int getScore() { return score; }
    public String getComment() { return comment; }
    public String getRatedAt() { return ratedAt; }
    public String toLine() {
        return String.join("|", id, studentId, classId, instructorId, String.valueOf(score), comment, ratedAt);
    }
}
