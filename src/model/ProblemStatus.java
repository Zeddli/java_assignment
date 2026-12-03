package model;

public enum ProblemStatus {
    OPEN, IN_PROGRESS, RESOLVED;   

    public static ProblemStatus fromString(String text){
        if (text == null || text.trim().isEmpty()){
            throw new IllegalArgumentException("Problem Status cannot be null or empty.");
        }
        String normalized = text.trim();
        for (ProblemStatus status : ProblemStatus.values()){
            if (status.name().equalsIgnoreCase(normalized)){
                return status;
            }
        }
        throw new IllegalArgumentException(
            "Problem Status must be one of the following: OPEN,IN_PROGRESS,RESOLVED.");
        }
        
        public boolean canTransitionTo(ProblemStatus nextStatus){
            if (this == OPEN && nextStatus == IN_PROGRESS){
                return true;
            }
            if (this == IN_PROGRESS && nextStatus == RESOLVED){
                return true;
            }
            return false;
        }
}