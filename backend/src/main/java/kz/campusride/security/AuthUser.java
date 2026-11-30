package kz.campusride.security;

import kz.campusride.user.Role;

/**
 * Authenticated principal stored in the security context.
 *
 * @param id    user id
 * @param email user e-mail
 * @param role  user role
 */
public record AuthUser(Long id, String email, Role role) {
}
