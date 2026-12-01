<?php
declare(strict_types=1);

namespace App\Models;

final class Notification extends BaseModel
{
    public static function create(int $userId, ?int $actorId, string $type, string $body): void
    {
        if ($userId === $actorId) {
            return;
        }
        $stmt = self::db()->prepare('INSERT INTO notifications (user_id, actor_id, type, body, created_at) VALUES (:user, :actor, :type, :body, NOW())');
        $stmt->execute(['user' => $userId, 'actor' => $actorId, 'type' => $type, 'body' => $body]);
    }

    public static function forVideoOwner(int $videoId, int $actorId, string $type, string $body): void
    {
        $stmt = self::db()->prepare('SELECT user_id FROM videos WHERE id = :id');
        $stmt->execute(['id' => $videoId]);
        self::create((int)$stmt->fetchColumn(), $actorId, $type, $body);
    }

    public static function recent(int $userId): array
    {
        $stmt = self::db()->prepare(
            'SELECT n.*, u.username actor_username, u.avatar actor_avatar
             FROM notifications n LEFT JOIN users u ON u.id = n.actor_id
             WHERE n.user_id = :id ORDER BY n.created_at DESC LIMIT 30'
        );
        $stmt->execute(['id' => $userId]);
        return $stmt->fetchAll();
    }
}
