<?php
declare(strict_types=1);

namespace App\Models;

final class Comment extends BaseModel
{
    public static function create(int $videoId, int $userId, string $body): array
    {
        $stmt = self::db()->prepare('INSERT INTO comments (video_id, user_id, body, created_at) VALUES (:video, :user, :body, NOW())');
        $stmt->execute(['video' => $videoId, 'user' => $userId, 'body' => $body]);
        self::db()->prepare('UPDATE videos SET comments_count = comments_count + 1 WHERE id = :id')->execute(['id' => $videoId]);
        Notification::forVideoOwner($videoId, $userId, 'comment', 'commented on your video');
        return self::find((int)self::db()->lastInsertId());
    }

    public static function reply(int $commentId, int $userId, string $body): array
    {
        $stmt = self::db()->prepare('INSERT INTO replies (comment_id, user_id, body, created_at) VALUES (:comment, :user, :body, NOW())');
        $stmt->execute(['comment' => $commentId, 'user' => $userId, 'body' => $body]);
        $owner = self::db()->prepare('SELECT user_id FROM comments WHERE id = :id');
        $owner->execute(['id' => $commentId]);
        Notification::create((int)$owner->fetchColumn(), $userId, 'reply', 'replied to your comment');
        return ['id' => (int)self::db()->lastInsertId(), 'body' => $body];
    }

    public static function forVideo(int $videoId): array
    {
        $stmt = self::db()->prepare(
            'SELECT c.*, u.username, u.avatar FROM comments c JOIN users u ON u.id = c.user_id
             WHERE c.video_id = :video ORDER BY c.created_at DESC LIMIT 50'
        );
        $stmt->execute(['video' => $videoId]);
        return $stmt->fetchAll();
    }

    private static function find(int $id): array
    {
        $stmt = self::db()->prepare('SELECT c.*, u.username, u.avatar FROM comments c JOIN users u ON u.id = c.user_id WHERE c.id = :id');
        $stmt->execute(['id' => $id]);
        return $stmt->fetch();
    }
}
