package repository;

import model.Booking;
import model.InstructorRating;

public class InstructorRatingRepository
        extends BaseRepository<InstructorRating> {

    private final BookingRepository bookingRepository =
            new BookingRepository();

    public InstructorRatingRepository() {
        super("ratings.txt");
    }

    @Override
    protected InstructorRating fromFields(String[] f) {

        // Retrieve the class associated with the student's booking.
        Booking booking = bookingRepository.findById(f[1]);

        if (booking == null) {
            throw new IllegalArgumentException(
                    "Booking not found: " + f[1]);
        }

        return new InstructorRating(
                f[0],
                f[2],
                booking.getClassId(),
                f[3],
                Integer.parseInt(f[4]),
                f[5],
                f[6]
        );
    }
}