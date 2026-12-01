<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\Auth;
use App\Core\Controller;
use App\Models\Comment;
use App\Models\Hashtag;
use App\Models\Notification;
use App\Models\User;
use App\Models\Video;

final class ApiController extends Controller
{
    public function feed(): void
    {
        $this->json(['videos' => Video::feed(Auth::id(), (string)($_GET['mode'] ?? 'home'), (int)($_GET['offset'] ?? 0))]);
    }

    public function search(): void
    {
        $q = trim((string)($_GET['q'] ?? ''));
        $this->json(['users' => User::search($q), 'videos' => Video::search($q), 'hashtags' => Hashtag::search($q)]);
    }

    public function notifications(): void
    {
        $user = Auth::requireUser();
        $this->json(['notifications' => Notification::recent((int)$user['id'])]);
    }

    public function likeVideo(): void
    {
        $user = Auth::requireUser();
        $this->json(['liked' => Video::toggleLike((int)$_POST['video_id'], (int)$user['id'])]);
    }

    public function saveVideo(): void
    {
        $user = Auth::requireUser();
        $this->json(['saved' => Video::toggleSave((int)$_POST['video_id'], (int)$user['id'])]);
    }

    public function viewVideo(): void
    {
        Video::addView((int)$_POST['video_id'], Auth::id(), $_SERVER['REMOTE_ADDR'] ?? 'local');
        $this->json(['ok' => true]);
    }

    public function reportVideo(): void
    {
        $user = Auth::requireUser();
        $stmt = \App\Core\Database::pdo()->prepare(
            'INSERT INTO reports (reporter_id, video_id, reason, details, created_at) VALUES (:reporter, :video, :reason, :details, NOW())'
        );
        $stmt->execute([
            'reporter' => (int)$user['id'],
            'video' => (int)$_POST['video_id'],
            'reason' => trim((string)$_POST['reason']),
            'details' => trim((string)($_POST['details'] ?? '')),
        ]);
        $this->json(['ok' => true]);
    }

    public function comment(): void
    {
        $user = Auth::requireUser();
        $this->json(['comment' => Comment::create((int)$_POST['video_id'], (int)$user['id'], trim((string)$_POST['body']))]);
    }

    public function reply(): void
    {
        $user = Auth::requireUser();
        $this->json(['reply' => Comment::reply((int)$_POST['comment_id'], (int)$user['id'], trim((string)$_POST['body']))]);
    }

    public function startLive(): void
    {
        $user = Auth::requireUser();
        $stmt = \App\Core\Database::pdo()->prepare('INSERT INTO live_streams (user_id, title, status, started_at) VALUES (:user, :title, "live", NOW())');
        $stmt->execute(['user' => (int)$user['id'], 'title' => trim((string)($_POST['title'] ?? 'Live now'))]);
        $this->json(['live_id' => (int)\App\Core\Database::pdo()->lastInsertId()]);
    }

    public function endLive(): void
    {
        $user = Auth::requireUser();
        $stmt = \App\Core\Database::pdo()->prepare('UPDATE live_streams SET status = "ended", ended_at = NOW() WHERE id = :id AND user_id = :user');
        $stmt->execute(['id' => (int)$_POST['live_id'], 'user' => (int)$user['id']]);
        $this->json(['ok' => true]);
    }
}
