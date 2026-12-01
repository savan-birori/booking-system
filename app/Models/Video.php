<?php
declare(strict_types=1);

namespace App\Models;

final class Video extends BaseModel
{
    public static function create(array $data): int
    {
        $stmt = self::db()->prepare(
            'INSERT INTO videos (user_id, category_id, video_path, thumbnail_path, caption, privacy, status, scheduled_at, duration_seconds, size_bytes, created_at)
             VALUES (:user_id, :category_id, :video_path, :thumbnail_path, :caption, :privacy, :status, :scheduled_at, :duration_seconds, :size_bytes, NOW())'
        );
        $stmt->execute($data);
        $id = (int)self::db()->lastInsertId();
        Hashtag::syncForVideo($id, $data['caption']);
        return $id;
    }

    public static function feed(?int $userId, string $mode = 'home', int $offset = 0): array
    {
        $where = "v.status = 'published' AND v.privacy = 'public'";
        if ($mode === 'following' && $userId) {
            $where .= ' AND v.user_id IN (SELECT followed_id FROM followers WHERE follower_id = :viewer)';
        }
        $order = $mode === 'trending' ? 'v.views_count DESC, v.likes_count DESC' : 'v.created_at DESC';
        $stmt = self::db()->prepare(
            "SELECT v.*, u.username, u.name, u.avatar,
             EXISTS(SELECT 1 FROM likes l WHERE l.video_id = v.id AND l.user_id = :user_id) AS liked,
             EXISTS(SELECT 1 FROM saved_videos s WHERE s.video_id = v.id AND s.user_id = :user_id) AS saved
             FROM videos v JOIN users u ON u.id = v.user_id
             WHERE $where ORDER BY $order LIMIT 12 OFFSET :offset"
        );
        $stmt->bindValue('user_id', $userId ?? 0);
        if ($mode === 'following' && $userId) {
            $stmt->bindValue('viewer', $userId);
        }
        $stmt->bindValue('offset', max(0, $offset), \PDO::PARAM_INT);
        $stmt->execute();
        return $stmt->fetchAll();
    }

    public static function find(int $id): ?array
    {
        $stmt = self::db()->prepare('SELECT * FROM videos WHERE id = :id');
        $stmt->execute(['id' => $id]);
        return $stmt->fetch() ?: null;
    }

    public static function byUser(int $userId, bool $includePrivate = false): array
    {
        $where = $includePrivate ? 'user_id = :id' : "user_id = :id AND status = 'published' AND privacy = 'public'";
        $stmt = self::db()->prepare("SELECT * FROM videos WHERE $where ORDER BY created_at DESC");
        $stmt->execute(['id' => $userId]);
        return $stmt->fetchAll();
    }

    public static function savedByUser(int $userId): array
    {
        $stmt = self::db()->prepare(
            'SELECT v.* FROM saved_videos s JOIN videos v ON v.id = s.video_id WHERE s.user_id = :id ORDER BY s.created_at DESC'
        );
        $stmt->execute(['id' => $userId]);
        return $stmt->fetchAll();
    }

    public static function update(int $id, int $userId, array $data): void
    {
        $stmt = self::db()->prepare(
            'UPDATE videos SET caption = :caption, privacy = :privacy, status = :status, scheduled_at = :scheduled_at, updated_at = NOW()
             WHERE id = :id AND user_id = :user_id'
        );
        $stmt->execute([
            'id' => $id,
            'user_id' => $userId,
            'caption' => $data['caption'],
            'privacy' => $data['privacy'],
            'status' => $data['status'],
            'scheduled_at' => $data['scheduled_at'],
        ]);
        Hashtag::syncForVideo($id, $data['caption']);
    }

    public static function delete(int $id, int $userId): void
    {
        $stmt = self::db()->prepare('UPDATE videos SET status = "deleted" WHERE id = :id AND user_id = :user_id');
        $stmt->execute(['id' => $id, 'user_id' => $userId]);
    }

    public static function toggleLike(int $videoId, int $userId): bool
    {
        $db = self::db();
        $exists = $db->prepare('SELECT id FROM likes WHERE video_id = :video AND user_id = :user');
        $exists->execute(['video' => $videoId, 'user' => $userId]);
        if ($exists->fetch()) {
            $db->prepare('DELETE FROM likes WHERE video_id = :video AND user_id = :user')->execute(['video' => $videoId, 'user' => $userId]);
            $db->prepare('UPDATE videos SET likes_count = GREATEST(likes_count - 1, 0) WHERE id = :id')->execute(['id' => $videoId]);
            return false;
        }
        $db->prepare('INSERT INTO likes (video_id, user_id, created_at) VALUES (:video, :user, NOW())')->execute(['video' => $videoId, 'user' => $userId]);
        $db->prepare('UPDATE videos SET likes_count = likes_count + 1 WHERE id = :id')->execute(['id' => $videoId]);
        Notification::forVideoOwner($videoId, $userId, 'like', 'liked your video');
        return true;
    }

    public static function toggleSave(int $videoId, int $userId): bool
    {
        $db = self::db();
        $stmt = $db->prepare('SELECT id FROM saved_videos WHERE video_id = :video AND user_id = :user');
        $stmt->execute(['video' => $videoId, 'user' => $userId]);
        if ($stmt->fetch()) {
            $db->prepare('DELETE FROM saved_videos WHERE video_id = :video AND user_id = :user')->execute(['video' => $videoId, 'user' => $userId]);
            return false;
        }
        $db->prepare('INSERT INTO saved_videos (video_id, user_id, created_at) VALUES (:video, :user, NOW())')->execute(['video' => $videoId, 'user' => $userId]);
        return true;
    }

    public static function addView(int $videoId, ?int $userId, string $ip): void
    {
        $stmt = self::db()->prepare('INSERT INTO video_views (video_id, user_id, ip_address, created_at) VALUES (:video, :user, :ip, NOW())');
        $stmt->execute(['video' => $videoId, 'user' => $userId, 'ip' => $ip]);
        self::db()->prepare('UPDATE videos SET views_count = views_count + 1 WHERE id = :id')->execute(['id' => $videoId]);
    }

    public static function search(string $query): array
    {
        $stmt = self::db()->prepare(
            "SELECT v.*, u.username, u.avatar FROM videos v JOIN users u ON u.id = v.user_id
             WHERE v.status = 'published' AND v.privacy = 'public' AND v.caption LIKE :q
             ORDER BY v.views_count DESC LIMIT 24"
        );
        $stmt->execute(['q' => '%' . $query . '%']);
        return $stmt->fetchAll();
    }
}
