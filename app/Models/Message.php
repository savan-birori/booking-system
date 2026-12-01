<?php
declare(strict_types=1);

namespace App\Models;

final class Message extends BaseModel
{
    public static function conversations(int $userId): array
    {
        $stmt = self::db()->prepare(
            'SELECT u.id, u.username, u.avatar, MAX(m.created_at) last_at
             FROM messages m JOIN users u ON u.id = IF(m.sender_id = :id, m.receiver_id, m.sender_id)
             WHERE m.sender_id = :id OR m.receiver_id = :id GROUP BY u.id ORDER BY last_at DESC'
        );
        $stmt->execute(['id' => $userId]);
        return $stmt->fetchAll();
    }

    public static function thread(int $userId, int $otherId): array
    {
        $stmt = self::db()->prepare(
            'SELECT m.*, s.username sender_username FROM messages m JOIN users s ON s.id = m.sender_id
             WHERE (sender_id = :me AND receiver_id = :other) OR (sender_id = :other AND receiver_id = :me)
             ORDER BY created_at ASC LIMIT 100'
        );
        $stmt->execute(['me' => $userId, 'other' => $otherId]);
        self::db()->prepare('UPDATE messages SET read_at = NOW() WHERE receiver_id = :me AND sender_id = :other AND read_at IS NULL')->execute(['me' => $userId, 'other' => $otherId]);
        return $stmt->fetchAll();
    }

    public static function send(int $from, int $to, string $body, ?string $mediaPath, string $mediaType): void
    {
        $stmt = self::db()->prepare(
            'INSERT INTO messages (sender_id, receiver_id, body, media_path, media_type, created_at)
             VALUES (:sender, :receiver, :body, :media, :type, NOW())'
        );
        $stmt->execute(['sender' => $from, 'receiver' => $to, 'body' => $body, 'media' => $mediaPath, 'type' => $mediaType]);
        Notification::create($to, $from, 'message', 'sent you a message');
    }
}
