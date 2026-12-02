package kz.campusride.user;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import kz.campusride.common.BadRequestException;
import kz.campusride.common.ConflictException;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.UnauthorizedException;
import kz.campusride.config.CampusRideProperties;
import kz.campusride.security.JwtService;
import kz.campusride.security.LoginAttemptLimiter;
import kz.campusride.user.dto.UserDtos.AuthResponse;
import kz.campusride.user.dto.UserDtos.LoginRequest;
import kz.campusride.user.dto.UserDtos.RegisterRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration and login. Only university e-mail domains are accepted.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String TOKEN_TYPE = "Bearer";
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final FacultyRepository facultyRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptLimiter loginLimiter;
    private final UserMapper userMapper;
    private final List<String> allowedDomains;
    /** Hash compared against when the e-mail is unknown, so response time does not reveal registered e-mails. */
    private final String dummyHash;

    public AuthService(UserRepository userRepository, FacultyRepository facultyRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, UserMapper userMapper,
                       LoginAttemptLimiter loginLimiter, CampusRideProperties properties) {
        this.userRepository = userRepository;
        this.facultyRepository = facultyRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginLimiter = loginLimiter;
        this.userMapper = userMapper;
        this.allowedDomains = properties.allowedEmailDomains().stream()
                .map(domain -> domain.strip().toLowerCase(Locale.ROOT))
                .toList();
        this.dummyHash = passwordEncoder.encode("timing-attack-protection");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (request.role() == Role.ADMIN) {
            throw new BadRequestException("ROLE_NOT_ALLOWED", "Administrators cannot self-register");
        }
        if (!isUniversityEmail(email)) {
            throw new BadRequestException("EMAIL_DOMAIN_NOT_ALLOWED",
                    "Use your university e-mail (" + String.join(", ", allowedDomains) + ")");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("EMAIL_TAKEN", "E-mail is already registered");
        }
        if (exceedsBcryptLimit(request.password())) {
            throw new BadRequestException("PASSWORD_TOO_LONG", "Password must not exceed 72 bytes");
        }
        Faculty faculty = findFaculty(request.facultyId());
        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName().strip(),
                request.role(), faculty);
        user.setPhone(request.phone());
        userRepository.save(user);
        log.info("User registered: id={}, role={}", user.getId(), user.getRole());
        return authResponse(user);
    }

    /**
     * Logs in. Failed attempts are limited per e-mail and per client address.
     *
     * @param request credentials
     * @param address client address
     * @return token and profile
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, String address) {
        String email = normalize(request.email());
        loginLimiter.check(email, address);
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean passwordMatches = !exceedsBcryptLimit(request.password())
                && passwordEncoder.matches(request.password(), hash);
        if (user == null || !passwordMatches) {
            loginLimiter.recordFailure(email, address);
            log.info("Failed login attempt from {}", address);
            throw new UnauthorizedException("BAD_CREDENTIALS", "Invalid email or password");
        }
        loginLimiter.recordSuccess(email);
        if (!user.isEnabled()) {
            throw new ForbiddenException("ACCOUNT_BLOCKED", "Account is blocked");
        }
        return authResponse(user);
    }

    Faculty findFaculty(Long facultyId) {
        if (facultyId == null) {
            return null;
        }
        return facultyRepository.findById(facultyId)
                .orElseThrow(() -> new BadRequestException("FACULTY_NOT_FOUND", "Faculty does not exist"));
    }

    boolean isUniversityEmail(String email) {
        int at = email.lastIndexOf('@');
        if (at < 0) {
            return false;
        }
        String domain = email.substring(at + 1);
        return allowedDomains.stream().anyMatch(allowed -> domain.equals(allowed) || domain.endsWith("." + allowed));
    }

    private AuthResponse authResponse(User user) {
        return new AuthResponse(jwtService.issue(user), TOKEN_TYPE, jwtService.expiresInSeconds(),
                userMapper.toResponse(user));
    }

    /** BCrypt silently uses only the first 72 bytes; multi-byte letters reach that limit earlier. */
    private static boolean exceedsBcryptLimit(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
