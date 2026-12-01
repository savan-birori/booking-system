package org.digitalwallet.users.profile;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ProfileRepository {
    private final JdbcTemplate jdbc;
    public ProfileRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private final RowMapper<ProfileDtos.ProfileResponse> mapper = (rs, row) -> map(rs);

    public void create(String id, ProfileDtos.CreateProfileRequest request) {
        jdbc.update("INSERT INTO user_profile(id,auth_user_id,first_name,last_name,phone_e164) VALUES(?,?,?,?,?)",
                id, request.authUserId(), request.firstName().trim(), request.lastName().trim(), emptyToNull(request.phoneE164()));
    }
    public Optional<ProfileDtos.ProfileResponse> findByAuthUserId(String id) {
        return jdbc.query("SELECT * FROM user_profile WHERE auth_user_id=?", mapper, id).stream().findFirst();
    }
    public int update(String authUserId, ProfileDtos.UpdateProfileRequest request) {
        return jdbc.update("UPDATE user_profile SET first_name=?,last_name=?,phone_e164=? WHERE auth_user_id=?",
                request.firstName().trim(), request.lastName().trim(), emptyToNull(request.phoneE164()), authUserId);
    }
    public int delete(String authUserId) { return jdbc.update("DELETE FROM user_profile WHERE auth_user_id=?", authUserId); }
    public void audit(String actor, String action, String targetId) {
        jdbc.update("INSERT INTO audit_log(actor_user_id,action,target_type,target_id) VALUES(?,?,?,?)",
                actor, action, "USER_PROFILE", targetId);
    }
    private static String emptyToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static ProfileDtos.ProfileResponse map(ResultSet rs) throws SQLException {
        return new ProfileDtos.ProfileResponse(rs.getString("id"), rs.getString("auth_user_id"),
                rs.getString("first_name"), rs.getString("last_name"), rs.getString("phone_e164"),
                rs.getString("status"), rs.getTimestamp("created_at").toInstant().toString(),
                rs.getTimestamp("updated_at").toInstant().toString());
    }
}
