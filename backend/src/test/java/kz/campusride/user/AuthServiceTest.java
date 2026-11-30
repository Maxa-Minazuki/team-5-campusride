package kz.campusride.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import kz.campusride.common.ApiException;
import kz.campusride.config.CampusRideProperties;
import kz.campusride.security.JwtService;
import kz.campusride.user.dto.UserDtos.LoginRequest;
import kz.campusride.user.dto.UserDtos.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private FacultyRepository facultyRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private UserMapper userMapper;

    private AuthService service;

    @BeforeEach
    void setUp() {
        CampusRideProperties properties = new CampusRideProperties(
                new CampusRideProperties.Jwt("x".repeat(32), Duration.ofHours(1)),
                List.of("edu.kz", " University.KZ "), List.of(), new CampusRideProperties.Seed(false), null);
        lenient().when(passwordEncoder.encode(anyString())).thenReturn("hash");
        service = new AuthService(userRepository, facultyRepository, passwordEncoder, jwtService, userMapper,
                properties);
    }

    private String codeOf(Runnable action) {
        try {
            action.run();
        } catch (ApiException ex) {
            return ex.getCode();
        }
        return null;
    }

    private static RegisterRequest register(String email, Role role, String password) {
        return new RegisterRequest(email, password, "Test User", role, null, null);
    }

    @Test
    void shouldAcceptUniversityDomainsAndSubdomains() {
        assertThat(service.isUniversityEmail("a@edu.kz")).isTrue();
        assertThat(service.isUniversityEmail("a@stud.kbtu.edu.kz")).isTrue();
        assertThat(service.isUniversityEmail("a@university.kz")).isTrue();
    }

    @Test
    void shouldRejectLookalikeDomains() {
        assertThat(service.isUniversityEmail("a@gmail.com")).isFalse();
        assertThat(service.isUniversityEmail("a@fakeedu.kz")).isFalse();
        assertThat(service.isUniversityEmail("a@edu.kz.evil.com")).isFalse();
    }

    @Test
    void shouldNotAllowAdminSelfRegistration() {
        assertThat(codeOf(() -> service.register(register("a@edu.kz", Role.ADMIN, "abc12345"))))
                .isEqualTo("ROLE_NOT_ALLOWED");
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectTakenEmail_caseInsensitive() {
        when(userRepository.existsByEmailIgnoreCase("taken@edu.kz")).thenReturn(true);

        assertThat(codeOf(() -> service.register(register("  Taken@EDU.kz ", Role.PASSENGER, "abc12345"))))
                .isEqualTo("EMAIL_TAKEN");
    }

    @Test
    void shouldRejectPasswordLongerThan72Bytes() {
        String cyrillic = "пароль1".repeat(6);

        assertThat(codeOf(() -> service.register(register("a@edu.kz", Role.PASSENGER, cyrillic))))
                .isEqualTo("PASSWORD_TOO_LONG");
    }

    @Test
    void shouldReturnSameError_forUnknownEmailAndWrongPassword() {
        User user = new User("known@edu.kz", "real-hash", "Known", Role.PASSENGER, null);
        when(userRepository.findByEmailIgnoreCase("known@edu.kz")).thenReturn(Optional.of(user));
        when(userRepository.findByEmailIgnoreCase("ghost@edu.kz")).thenReturn(Optional.empty());

        assertThat(codeOf(() -> service.login(new LoginRequest("known@edu.kz", "wrong1234"))))
                .isEqualTo("BAD_CREDENTIALS");
        assertThat(codeOf(() -> service.login(new LoginRequest("ghost@edu.kz", "wrong1234"))))
                .isEqualTo("BAD_CREDENTIALS");
        verify(passwordEncoder).matches("wrong1234", "hash");
    }

    @Test
    void shouldRejectLogin_whenAccountBlocked() {
        User user = new User("blocked@edu.kz", "real-hash", "Blocked", Role.PASSENGER, null);
        user.setEnabled(false);
        when(userRepository.findByEmailIgnoreCase("blocked@edu.kz")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("right1234", "real-hash")).thenReturn(true);

        assertThat(codeOf(() -> service.login(new LoginRequest("blocked@edu.kz", "right1234"))))
                .isEqualTo("ACCOUNT_BLOCKED");
    }
}
