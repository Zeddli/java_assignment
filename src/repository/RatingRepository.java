
package repository;

import model.Rating;

/** Stores Student ratings using the shared booking-based ratings.txt format. */
public class RatingRepository extends BaseRepository<Rating> {

    public RatingRepository() {
        super("ratings.txt");
    }

    @Override
    protected Rating fromFields(String[] fields) {
        return Rating.fromFields(fields);
    }

    /** Each attended booking can be rated at most once. */
    public boolean hasRatedBooking(String bookingId) {

        for (Rating rating : findAll()) {
            if (rating.getBookingId().equals(bookingId)) {
                return true;
            }
        }

        return false;
    }
}
