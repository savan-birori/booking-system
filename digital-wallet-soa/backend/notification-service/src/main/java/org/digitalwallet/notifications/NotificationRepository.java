package org.digitalwallet.notifications;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class NotificationRepository {
    private final JdbcTemplate jdbc;
    public NotificationRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional
    public void create(NotificationDtos.CreateRequest request) {
        jdbc.update("INSERT IGNORE INTO notification(id,event_key,recipient_user_id,notification_type,title,body,transaction_reference) VALUES(UUID(),?,?,?,?,?,?)",
                request.eventKey(), request.recipientUserId(), request.notificationType(), request.title(), request.body(), request.transactionReference());
    }

    public List<NotificationDtos.NotificationResponse> list(String userId, int limit, int offset) {
        return jdbc.query("SELECT id,notification_type,title,body,transaction_reference,read_at,created_at FROM notification WHERE recipient_user_id=? ORDER BY created_at DESC LIMIT ? OFFSET ?",
                (rs, row) -> map(rs), userId, limit, offset);
    }

    @Transactional
    public Optional<NotificationDtos.NotificationResponse> markRead(String id, String userId) {
        jdbc.update("UPDATE notification SET read_at=COALESCE(read_at,CURRENT_TIMESTAMP(6)) WHERE id=? AND recipient_user_id=?", id, userId);
        return jdbc.query("SELECT id,notification_type,title,body,transaction_reference,read_at,created_at FROM notification WHERE id=? AND recipient_user_id=?",
                (rs, row) -> map(rs), id, userId).stream().findFirst();
    }

    private NotificationDtos.NotificationResponse map(ResultSet rs) throws SQLException {
        var created = rs.getTimestamp("created_at"); var read = rs.getTimestamp("read_at");
        return new NotificationDtos.NotificationResponse(rs.getString("id"), rs.getString("notification_type"),
                rs.getString("title"), rs.getString("body"), rs.getString("transaction_reference"), read != null,
                created == null ? null : created.toInstant().toString(), read == null ? null : read.toInstant().toString());
    }
}
