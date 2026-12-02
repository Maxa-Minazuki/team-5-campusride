package kz.campusride.seed;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import kz.campusride.booking.Booking;
import kz.campusride.booking.BookingRepository;
import kz.campusride.chat.ChatMessage;
import kz.campusride.chat.ChatMessageRepository;
import kz.campusride.complaint.Complaint;
import kz.campusride.complaint.ComplaintReason;
import kz.campusride.complaint.ComplaintRepository;
import kz.campusride.config.CampusRideProperties;
import kz.campusride.geo.GeoPoint;
import kz.campusride.rating.Rating;
import kz.campusride.rating.RatingRepository;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripRepository;
import kz.campusride.user.FacultyRepository;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.user.UserRepository;
import kz.campusride.vehicle.Vehicle;
import kz.campusride.vehicle.VehicleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fills an empty database with demo users, vehicles, trips, bookings, chat and ratings
 * so the application can be shown right after {@code docker compose up}.
 * Disabled with {@code SEED_DEMO_DATA=false}. All demo accounts use {@link #DEMO_PASSWORD}.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {

    public static final String DEMO_PASSWORD = "Campus2026";
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final ZoneId ALMATY = ZoneId.of("Asia/Almaty");

    private static final Place ORBITA = new Place("мкр. Орбита-1, 14", 43.2026, 76.8913);
    private static final Place AKSAI = new Place("мкр. Аксай-4, 21", 43.2290, 76.8380);
    private static final Place CAMPUS_TOWN = new Place("Студенческий городок, пр. аль-Фараби, 71", 43.2236, 76.9213);
    private static final Place MAIN_BUILDING = new Place("Главный корпус университета, ул. Толе би, 59",
            43.2556, 76.9441);
    private static final Place SAMAL = new Place("мкр. Самал-2, 58", 43.2330, 76.9560);

    private final CampusRideProperties properties;
    private final UserRepository users;
    private final FacultyRepository faculties;
    private final VehicleRepository vehicles;
    private final TripRepository trips;
    private final BookingRepository bookings;
    private final ChatMessageRepository messages;
    private final RatingRepository ratings;
    private final ComplaintRepository complaints;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoDataSeeder(CampusRideProperties properties, UserRepository users, FacultyRepository faculties,
                          VehicleRepository vehicles, TripRepository trips, BookingRepository bookings,
                          ChatMessageRepository messages, RatingRepository ratings, ComplaintRepository complaints,
                          PasswordEncoder passwordEncoder, Clock clock) {
        this.properties = properties;
        this.users = users;
        this.faculties = faculties;
        this.vehicles = vehicles;
        this.trips = trips;
        this.bookings = bookings;
        this.messages = messages;
        this.ratings = ratings;
        this.complaints = complaints;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!properties.seed().enabled() || users.count() > 0) {
            return;
        }
        String hash = passwordEncoder.encode(DEMO_PASSWORD);
        user("admin@campus.edu.kz", "Ерлан Бекұлы", Role.ADMIN, null, hash);
        User aidar = user("aidar@campus.edu.kz", "Айдар Сейітов", Role.DRIVER, "IT", hash);
        User dana = user("dana@campus.edu.kz", "Дана Ермекова", Role.DRIVER, "BUS", hash);
        User timur = user("timur@campus.edu.kz", "Тимур Ахметов", Role.DRIVER, "ENG", hash);
        User aigerim = user("aigerim@campus.edu.kz", "Айгерім Нұрланқызы", Role.PASSENGER, "IT", hash);
        User arman = user("arman@campus.edu.kz", "Арман Қасымов", Role.PASSENGER, "LAW", hash);
        User madina = user("madina@campus.edu.kz", "Мадина Серікова", Role.PASSENGER, "MED", hash);

        Vehicle camry = vehicles.save(new Vehicle(aidar, "Toyota", "Camry", "Ақ", "123 ABC 02", 4));
        Vehicle tucson = vehicles.save(new Vehicle(dana, "Hyundai", "Tucson", "Сұр", "777 KZT 02", 4));
        Vehicle cobalt = vehicles.save(new Vehicle(timur, "Chevrolet", "Cobalt", "Қара", "505 DTS 02", 4));

        seedActiveTrips(aidar, camry, dana, tucson, timur, cobalt, aigerim, arman, madina);
        seedCompletedTrip(timur, cobalt, aigerim, madina);
        log.info("Demo data created: 7 users (password {}), 3 vehicles, 7 trips", DEMO_PASSWORD);
    }

    private void seedActiveTrips(User aidar, Vehicle camry, User dana, Vehicle tucson, User timur, Vehicle cobalt,
                                 User aigerim, User arman, User madina) {
        Instant now = clock.instant();
        Trip soon = trip(aidar, camry, ORBITA, MAIN_BUILDING, now.plus(Duration.ofMinutes(40)), 3, 400,
                "Орбита-1, 3-подъезд жанында күтемін", now);
        Booking aigerimSoon = book(soon, aigerim, 1, now);
        aigerimSoon.confirm();
        systemMessage(soon, "PASSENGER_JOINED|" + aigerim.getFullName(), now);
        chat(soon, aidar, "Сәлем! Подъезд жанында тұрамын, ақ Camry.", now.plusSeconds(60));
        chat(soon, aigerim, "Рахмет! 5 минутта шығамын.", now.plusSeconds(120));

        Trip pending = trip(dana, tucson, AKSAI, MAIN_BUILDING, now.plus(Duration.ofHours(2)), 4, 500, null, now);
        book(pending, arman, 1, now);

        Trip full = trip(aidar, camry, SAMAL, MAIN_BUILDING, now.plus(Duration.ofHours(5)), 2, 350, null, now);
        book(full, madina, 1, now).confirm();
        book(full, arman, 1, now).confirm();

        trip(timur, cobalt, CAMPUS_TOWN, MAIN_BUILDING, tomorrowAt(8, 0), 3, 300, "Кондиционер бар", now);
        trip(aidar, camry, MAIN_BUILDING, CAMPUS_TOWN, tomorrowAt(18, 30), 2, 300, null, now);
        trip(dana, tucson, MAIN_BUILDING, AKSAI, tomorrowAt(17, 0), 3, 450, "Багажға орын бар", now);
    }

    private void seedCompletedTrip(User driver, Vehicle vehicle, User first, User second) {
        Instant created = clock.instant().minus(Duration.ofDays(3));
        Trip done = trip(driver, vehicle, CAMPUS_TOWN, MAIN_BUILDING, created.plus(Duration.ofHours(2)), 3, 300,
                null, created);
        book(done, first, 1, created).confirm();
        book(done, second, 1, created).confirm();
        done.start();
        done.complete();
        Instant ratedAt = created.plus(Duration.ofHours(3));
        ratings.save(new Rating(done, first, driver, 5, "Өте ұқыпты жүргізуші!", ratedAt));
        ratings.save(new Rating(done, second, driver, 4, "Уақытында келді", ratedAt));
        ratings.save(new Rating(done, driver, first, 5, null, ratedAt));
        ratings.save(new Rating(done, driver, second, 5, null, ratedAt));
        complaints.save(new Complaint(done, second, driver, ComplaintReason.RUDE_BEHAVIOUR,
                "Жолда музыканы өте қатты қойды, өтінсем де бәсеңдетпеді", ratedAt));
    }

    private User user(String email, String name, Role role, String facultyCode, String hash) {
        User user = new User(email, hash, name, role,
                facultyCode == null ? null : faculties.findByCode(facultyCode).orElse(null));
        return users.save(user);
    }

    private Trip trip(User driver, Vehicle vehicle, Place from, Place to, Instant departure, int seats, int price,
                      String notes, Instant createdAt) {
        return trips.save(Trip.builder()
                .driver(driver).vehicle(vehicle)
                .from(from.address(), new GeoPoint(from.lat(), from.lng()))
                .to(to.address(), new GeoPoint(to.lat(), to.lng()))
                .departureTime(departure).seats(seats).pricePerSeat(price).notes(notes)
                .createdAt(createdAt)
                .build());
    }

    private Booking book(Trip trip, User passenger, int seats, Instant at) {
        trip.reserveSeats(seats);
        return bookings.save(new Booking(trip, passenger, seats, at));
    }

    private void chat(Trip trip, User sender, String text, Instant at) {
        messages.save(ChatMessage.fromUser(trip, sender, text, at));
    }

    private void systemMessage(Trip trip, String code, Instant at) {
        messages.save(ChatMessage.systemNotice(trip, code, at));
    }

    private Instant tomorrowAt(int hour, int minute) {
        return LocalDate.now(clock.withZone(ALMATY)).plusDays(1).atTime(LocalTime.of(hour, minute))
                .atZone(ALMATY).toInstant();
    }

    private record Place(String address, double lat, double lng) {
    }
}
