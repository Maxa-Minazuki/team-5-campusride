package kz.campusride.security;

import java.security.Principal;
import kz.campusride.user.Role;

/**
 * Authenticated principal stored in the security context. The principal name is the
 * user id, which is also the address of the user's personal WebSocket queues.
 *
 * @param id    user id
 * @param email user e-mail
 * @param role  user role
 */
public record AuthUser(Long id, String email, Role role) implements Principal {

    @Override
    public String getName() {
        return String.valueOf(id);
    }
}
