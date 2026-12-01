<?php
declare(strict_types=1);

namespace App\Models;

final class Hashtag extends BaseModel
{
    public static function syncForVideo(int $videoId, string $caption): void
    {
        preg_match_all('/#([\p{L}\p{N}_]+)/u', $caption, $matches);
        self::db()->prepare('DELETE FROM video_hashtags WHERE video_id = :id')->execute(['id' => $videoId]);
        foreach (array_unique($matches[1] ?? []) as $tag) {
            $tag = mb_strtolower($tag);
            self::db()->prepare('INSERT IGNORE INTO hashtags (name, created_at) VALUES (:name, NOW())')->execute(['name' => $tag]);
            $id = (int)self::db()->lastInsertId();
            if (!$id) {
                $stmt = self::db()->prepare('SELECT id FROM hashtags WHERE name = :name');
                $stmt->execute(['name' => $tag]);
                $id = (int)$stmt->fetchColumn();
            }
            self::db()->prepare('INSERT IGNORE INTO video_hashtags (video_id, hashtag_id) VALUES (:video, :tag)')->execute(['video' => $videoId, 'tag' => $id]);
        }
    }

    public static function trending(): array
    {
        return self::db()->query(
            'SELECT h.name, COUNT(vh.video_id) uses FROM hashtags h
             JOIN video_hashtags vh ON vh.hashtag_id = h.id GROUP BY h.id ORDER BY uses DESC LIMIT 12'
        )->fetchAll();
    }

    public static function search(string $query): array
    {
        $stmt = self::db()->prepare('SELECT name FROM hashtags WHERE name LIKE :q ORDER BY name LIMIT 15');
        $stmt->execute(['q' => '%' . ltrim($query, '#') . '%']);
        return $stmt->fetchAll();
    }
}
