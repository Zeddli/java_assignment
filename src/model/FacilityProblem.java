package model;

/** Shared contract for the Instructor and Facilities Officer modules. */
public class FacilityProblem implements Storable {
    private final String id, instructorId, room, category, description, status, reportedAt, resolution;
    public FacilityProblem(String id, String instructorId, String room, String category,
            String description, String status, String reportedAt, String resolution) {
        this.id = id; this.instructorId = instructorId; this.room = room; this.category = category;
        this.description = description; this.status = status; this.reportedAt = reportedAt; this.resolution = resolution;
    }
    public static FacilityProblem fromFields(String[] f) {
        return new FacilityProblem(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7]);
    }
    public String getId() { return id; }
    public String getInstructorId() { return instructorId; }
    public String getRoom() { return room; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public String getReportedAt() { return reportedAt; }
    public String getResolution() { return resolution; }
    public String toLine() {
        return String.join("|", id, instructorId, room, category, description, status, reportedAt, resolution);
    }
}
