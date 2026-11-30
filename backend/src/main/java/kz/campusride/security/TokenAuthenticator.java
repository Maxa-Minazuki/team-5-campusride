package kz.campusride.security;

import java.util.List;
import java.util.Optional;
import kz.campusride.user.UserRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/**
 * Turns a bearer token into a Spring {@link Authentication}. Shared by the HTTP filter
 * and the WebSocket interceptor so both channels apply exactly the same rules.
 */
@Component
public class TokenAuthenticator {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public TokenAuthenticator(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    /**
     * Authenticates an Authorization header value.
     *
     * @param header value like "Bearer &lt;token&gt;", may be null
     * @return authentication of an existing enabled user, or empty
     */
    public Optional<Authentication> authenticate(String header) {
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return Optional.empty();
        }
        return jwtService.parseUserId(header.substring(BEARER_PREFIX.length()).strip())
                .flatMap(userRepository::findById)
                .filter(user -> user.isEnabled())
                .map(user -> {
                    AuthUser principal = new AuthUser(user.getId(), user.getEmail(), user.getRole());
                    return new UsernamePasswordAuthenticationToken(principal, null,
                            List.of(new SimpleGrantedAuthority(user.getRole().authority())));
                });
    }
}
