<?php
declare(strict_types=1);

namespace App\Models;

final class Social extends BaseModel
{
    public static function toggleFollow(int $followerId, int $followedId): bool
    {
        if ($followerId === $followedId) {
            return false;
        }
        $stmt = self::db()->prepare('SELECT id FROM followers WHERE follower_id = :follower AND followed_id = :followed');
        $stmt->execute(['follower' => $followerId, 'followed' => $followedId]);
        if ($stmt->fetch()) {
            self::db()->prepare('DELETE FROM followers WHERE follower_id = :follower AND followed_id = :followed')->execute(['follower' => $followerId, 'followed' => $followedId]);
            return false;
        }
        self::db()->prepare('INSERT INTO followers (follower_id, followed_id, created_at) VALUES (:follower, :followed, NOW())')->execute(['follower' => $followerId, 'followed' => $followedId]);
        Notification::create($followedId, $followerId, 'follow', 'started following you');
        return true;
    }

    public static function stats(int $userId): array
    {
        $db = self::db();
        $followers = $db->prepare('SELECT COUNT(*) FROM followers WHERE followed_id = :id');
        $following = $db->prepare('SELECT COUNT(*) FROM followers WHERE follower_id = :id');
        $likes = $db->prepare('SELECT COALESCE(SUM(likes_count), 0) FROM videos WHERE user_id = :id');
        foreach ([$followers, $following, $likes] as $stmt) {
            $stmt->execute(['id' => $userId]);
        }
        return ['followers' => (int)$followers->fetchColumn(), 'following' => (int)$following->fetchColumn(), 'likes' => (int)$likes->fetchColumn()];
    }

    public static function isFollowing(int $viewerId, int $targetId): bool
    {
        $stmt = self::db()->prepare('SELECT 1 FROM followers WHERE follower_id = :viewer AND followed_id = :target');
        $stmt->execute(['viewer' => $viewerId, 'target' => $targetId]);
        return (bool)$stmt->fetchColumn();
    }

    public static function suggestions(int $viewerId): array
    {
        $stmt = self::db()->prepare(
            'SELECT id, name, username, avatar, bio FROM users
             WHERE id <> :id AND is_banned = 0
             AND id NOT IN (SELECT followed_id FROM followers WHERE follower_id = :id)
             ORDER BY followers_count DESC, created_at DESC LIMIT 8'
        );
        $stmt->execute(['id' => $viewerId]);
        return $stmt->fetchAll();
    }
}
