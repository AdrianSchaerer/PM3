package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.AuthenticatedUser;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.User;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.UserRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.PasswordUtil;

/**
 * Authentication service for user login.
 *
 * <p>Authenticates users against the user database stored in user.csv.
 * Passwords are verified using SHA-256 hashing with individual salts.</p>
 *
 * <p>This service replaced the previous hard-coded authentication system
 * to support dynamic user registration.</p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 2.0
 * @since 20.04.2026
 */
public class AuthService {

    private final UserRepository userRepository;

    /**
     * Creates a new AuthService with dependency injection.
     *
     * @param userRepository the repository for user data access
     */
    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Authenticates a user against the user database.
     *
     * @param username entered username
     * @param password entered password (plain text)
     * @return authenticated user including role, or {@code null} if credentials are invalid
     */
    public AuthenticatedUser authenticate(String username, String password) {
        if (username == null || password == null) {
            return null;
        }

        String trimmedUsername = username.trim();
        String trimmedPassword = password.trim();

        // Find user by username
        User user = userRepository.findByUsername(trimmedUsername).orElse(null);
        if (user == null) {
            return null; // User not found
        }

        // Verify password using stored hash and salt
        boolean passwordValid = PasswordUtil.verifyPassword(
                trimmedPassword,
                user.getSalt(),
                user.getPasswordHash()
        );

        if (!passwordValid) {
            return null; // Invalid password
        }

        // Authentication successful
        return new AuthenticatedUser(user.getUsername(), user.getRole());
    }
}
