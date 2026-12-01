<?php
declare(strict_types=1);

namespace App\Models;

final class AdminStats extends BaseModel
{
    public static function dashboard(): array
    {
        $db = self::db();
        return [
            'daily_users' => (int)$db->query('SELECT COUNT(*) FROM users WHERE created_at >= CURDATE()')->fetchColumn(),
            'monthly_users' => (int)$db->query('SELECT COUNT(*) FROM users WHERE created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)')->fetchColumn(),
            'total_videos' => (int)$db->query("SELECT COUNT(*) FROM videos WHERE status <> 'deleted'")->fetchColumn(),
            'views' => (int)$db->query('SELECT COUNT(*) FROM video_views')->fetchColumn(),
            'likes' => (int)$db->query('SELECT COUNT(*) FROM likes')->fetchColumn(),
            'comments' => (int)$db->query('SELECT COUNT(*) FROM comments')->fetchColumn(),
            'revenue' => 0,
            'active_users' => (int)$db->query('SELECT COUNT(*) FROM users WHERE updated_at >= DATE_SUB(NOW(), INTERVAL 15 MINUTE)')->fetchColumn(),
            'trending' => $db->query('SELECT id, caption, views_count, likes_count FROM videos ORDER BY views_count DESC LIMIT 8')->fetchAll(),
        ];
    }

    public static function reports(): array
    {
        return self::db()->query(
            'SELECT r.*, v.caption, u.username reporter FROM reports r
             JOIN users u ON u.id = r.reporter_id LEFT JOIN videos v ON v.id = r.video_id
             ORDER BY r.created_at DESC LIMIT 100'
        )->fetchAll();
    }
}
