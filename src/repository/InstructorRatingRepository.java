package repository;
import model.InstructorRating;
public class InstructorRatingRepository extends BaseRepository<InstructorRating> {
    public InstructorRatingRepository() { super("ratings.txt"); }
    @Override protected InstructorRating fromFields(String[] f) { return InstructorRating.fromFields(f); }
}
