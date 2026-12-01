package org.digitalwallet.authentication.auth;

import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuthRepository {
    private final JdbcTemplate jdbc;
    public AuthRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void create(String id, String email, String passwordHash) {
        jdbc.update("INSERT INTO auth_user (id,email,password_hash,role,status) VALUES (?,?,?,'CUSTOMER','ACTIVE')",
                id, email, passwordHash);
    }

    public Optional<AuthUser> findByEmail(String email) {
        return jdbc.query("SELECT id,email,password_hash,role,status FROM auth_user WHERE email=?",
                rs -> rs.next() ? Optional.of(new AuthUser(rs.getString("id"), rs.getString("email"),
                        rs.getString("password_hash"), rs.getString("role"), rs.getString("status"))) : Optional.empty(), email);
    }

    public void deleteById(String id) { jdbc.update("DELETE FROM auth_user WHERE id=?", id); }
    public record AuthUser(String id, String email, String passwordHash, String role, String status) {}
}
