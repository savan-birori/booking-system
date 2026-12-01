<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\Auth;
use App\Core\Controller;
use App\Core\Session;
use App\Core\Uploader;
use App\Models\Message;
use App\Models\User;

final class MessageController extends Controller
{
    public function index(): void
    {
        $user = Auth::requireUser();
        $otherId = (int)($_GET['user'] ?? 0);
        $this->view('messages/index', [
            'conversations' => Message::conversations((int)$user['id']),
            'other' => $otherId ? User::find($otherId) : null,
            'thread' => $otherId ? Message::thread((int)$user['id'], $otherId) : [],
        ]);
    }

    public function send(): void
    {
        $user = Auth::requireUser();
        try {
            $mediaPath = null;
            $mediaType = 'none';
            if (!empty($_FILES['media']['name'])) {
                $mediaType = str_starts_with((string)($_FILES['media']['type'] ?? ''), 'video/') ? 'video' : 'image';
                $mediaPath = $mediaType === 'video' ? Uploader::video($_FILES['media'], 'videos') : Uploader::image($_FILES['media'], 'messages');
            }
            Message::send((int)$user['id'], (int)$_POST['receiver_id'], trim((string)$_POST['body']), $mediaPath, $mediaType);
        } catch (\Throwable $e) {
            Session::flash('status', $e->getMessage());
        }
        $this->redirect('/messages?user=' . (int)$_POST['receiver_id']);
    }
}
