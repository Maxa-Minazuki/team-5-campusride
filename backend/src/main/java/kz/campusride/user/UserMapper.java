package kz.campusride.user;

import kz.campusride.rating.RatingRepository;
import kz.campusride.rating.RatingSummary;
import kz.campusride.user.dto.UserDtos.FacultyResponse;
import kz.campusride.user.dto.UserDtos.PublicUserResponse;
import kz.campusride.user.dto.UserDtos.UserResponse;
import org.springframework.stereotype.Component;

/**
 * Converts users into API views. Public views deliberately exclude e-mail and phone.
 */
@Component
public class UserMapper {

    private final RatingRepository ratingRepository;

    public UserMapper(RatingRepository ratingRepository) {
        this.ratingRepository = ratingRepository;
    }

    public UserResponse toResponse(User user) {
        RatingSummary rating = summary(user);
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                user.getRole(), toFaculty(user.getFaculty()), rating.roundedAverage(), rating.safeCount(),
                user.getCreatedAt());
    }

    public PublicUserResponse toPublic(User user) {
        RatingSummary rating = summary(user);
        return new PublicUserResponse(user.getId(), user.getFullName(), user.getRole(),
                toFaculty(user.getFaculty()), rating.roundedAverage(), rating.safeCount());
    }

    public static FacultyResponse toFaculty(Faculty faculty) {
        if (faculty == null) {
            return null;
        }
        return new FacultyResponse(faculty.getId(), faculty.getCode(), faculty.getNameKk(), faculty.getNameRu());
    }

    private RatingSummary summary(User user) {
        RatingSummary summary = ratingRepository.summaryFor(user.getId());
        return summary == null ? RatingSummary.empty() : summary;
    }
}
