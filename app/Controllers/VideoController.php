<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\Auth;
use App\Core\Controller;
use App\Core\Session;
use App\Core\Uploader;
use App\Core\VideoProcessor;
use App\Models\Video;

final class VideoController extends Controller
{
    public function create(): void
    {
        Auth::requireUser();
        $this->view('videos/upload');
    }

    public function store(): void
    {
        $user = Auth::requireUser();
        try {
            $video = Uploader::video($_FILES['video'] ?? []);
            $thumb = Uploader::image($_FILES['thumbnail'] ?? [], 'thumbnails');
            if (!$video) {
                throw new \RuntimeException('Choose an MP4 video.');
            }
            $processed = VideoProcessor::process($video, $thumb);
            Video::create([
                'user_id' => (int)$user['id'],
                'category_id' => $_POST['category_id'] ?: null,
                'video_path' => $processed['video_path'],
                'thumbnail_path' => $processed['thumbnail_path'],
                'caption' => trim((string)$_POST['caption']),
                'privacy' => $_POST['privacy'] ?? 'public',
                'status' => $_POST['status'] ?? 'published',
                'scheduled_at' => $_POST['scheduled_at'] ?: null,
                'duration_seconds' => $processed['duration_seconds'],
                'size_bytes' => (int)($_FILES['video']['size'] ?? 0),
            ]);
            Session::flash('status', 'Video uploaded.');
            $this->redirect('/');
        } catch (\Throwable $e) {
            Session::flash('status', $e->getMessage());
            $this->redirect('/upload');
        }
    }

    public function edit(): void
    {
        $user = Auth::requireUser();
        $video = Video::find((int)($_GET['id'] ?? 0));
        if (!$video || (int)$video['user_id'] !== (int)$user['id']) {
            http_response_code(404);
            exit('Video not found');
        }
        $this->view('videos/edit', compact('video'));
    }

    public function update(): void
    {
        $user = Auth::requireUser();
        Video::update((int)$_POST['id'], (int)$user['id'], [
            'caption' => trim((string)$_POST['caption']),
            'privacy' => $_POST['privacy'],
            'status' => $_POST['status'],
            'scheduled_at' => $_POST['scheduled_at'] ?: null,
        ]);
        Session::flash('status', 'Video updated.');
        $this->redirect('/u?username=' . $user['username']);
    }

    public function delete(): void
    {
        $user = Auth::requireUser();
        Video::delete((int)$_POST['id'], (int)$user['id']);
        Session::flash('status', 'Video deleted.');
        $this->redirect('/u?username=' . $user['username']);
    }
}
