package repository;
import model.FacilityProblem;
public class FacilityProblemRepository extends BaseRepository<FacilityProblem> {
    public FacilityProblemRepository() { super("facility_problems.txt"); }
    @Override protected FacilityProblem fromFields(String[] f) { return FacilityProblem.fromFields(f); }
}
