package model;
public enum EquipmentCondition {
    GOOD("Good"), FAIR("Fair"), DAMAGED("Damaged");

    // private final: assigned once in the constructor, never changed after.
    private final String displayName;

    EquipmentCondition(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static EquipmentCondition fromString(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Equipment condition cannot be null or empty.");
        }
        String normalized = text.trim(); // trim once, compare against the trimmed value
        for (EquipmentCondition condition : EquipmentCondition.values()) {
            if (condition.displayName.equalsIgnoreCase(normalized)) {
                return condition;
            }
        }
        throw new IllegalArgumentException(
            "Equipment condition must be one of the following: Good, Fair, Damaged.");
    }
}
