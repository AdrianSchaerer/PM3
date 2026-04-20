package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.AuthenticatedUser;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;

/**
 * Minimal authentication service with fixed demo credentials.
 *
 * <p>The service authenticates three hard-coded roles for UC-01 (Login):
 * Mitglied, Kassierer and Präsident. It deliberately avoids database access
 * to keep the implementation small and easy to test.</p>
 *
 * <p><strong>Demo credentials:</strong></p>
 * <ul>
 *   <li>mitglied / mitglied123</li>
 *   <li>kassierer / kassierer123</li>
 *   <li>admin / admin123</li>
 *   <li>praesident / praesident123</li>
 *   <li>präsident / präsident123</li>
 * </ul>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 19.04.2026
 */
public class AuthService {

    /**
     * Authenticates a user against the fixed demo credentials.
     *
     * @param username entered username
     * @param password entered password
     * @return authenticated user including role, or {@code null} if credentials are invalid
     */
    public AuthenticatedUser authenticate(String username, String password) {
        if (username == null || password == null) {
            return null;
        }

        String normalizedUsername = username.trim().toLowerCase();
        String normalizedPassword = password.trim();

        if ("mitglied".equals(normalizedUsername) && "mitglied123".equals(normalizedPassword)) {
            return new AuthenticatedUser("Mitglied", UserRole.MITGLIED);
        }
        if ("kassierer".equals(normalizedUsername) && "kassierer123".equals(normalizedPassword)) {
            return new AuthenticatedUser("Kassierer", UserRole.KASSIERER);
        }
        if (("admin".equals(normalizedUsername) || "praesident".equals(normalizedUsername) || "präsident".equals(normalizedUsername))
                && ("admin123".equals(normalizedPassword) || "praesident123".equals(normalizedPassword) || "präsident123".equals(normalizedPassword))) {
            return new AuthenticatedUser("Präsident", UserRole.ADMIN);
        }

        return null;
    }
}
