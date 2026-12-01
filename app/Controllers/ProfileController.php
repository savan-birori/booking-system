<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\Auth;
use App\Core\Controller;
use App\Core\Session;
use App\Core\Uploader;
use App\Models\Social;
use App\Models\User;
use App\Models\Video;

final class ProfileController extends Controller
{
    public function show(): void
    {
        $profile = User::findByUsername((string)($_GET['username'] ?? '')) ?? Auth::user();
        if (!$profile) {
            $this->redirect('/login');
        }
        $me = Auth::user();
        $this->view('profile/show', [
            'profile' => $profile,
            'stats' => Social::stats((int)$profile['id']),
            'videos' => Video::byUser((int)$profile['id'], $me && (int)$me['id'] === (int)$profile['id']),
            'saved' => $me && (int)$me['id'] === (int)$profile['id'] ? Video::savedByUser((int)$profile['id']) : [],
            'isFollowing' => $me ? Social::isFollowing((int)$me['id'], (int)$profile['id']) : false,
        ]);
    }

    public function edit(): void
    {
        $this->view('profile/edit', ['profile' => Auth::requireUser()]);
    }

    public function update(): void
    {
        $user = Auth::requireUser();
        try {
            User::updateProfile((int)$user['id'], [
                'name' => trim((string)$_POST['name']),
                'username' => trim((string)$_POST['username']),
                'bio' => trim((string)$_POST['bio']),
                'avatar' => Uploader::image($_FILES['avatar'] ?? [], 'avatars'),
                'cover_photo' => Uploader::image($_FILES['cover_photo'] ?? [], 'covers'),
            ]);
            Session::flash('status', 'Profile updated.');
        } catch (\Throwable $e) {
            Session::flash('status', $e->getMessage());
        }
        $this->redirect('/profile/edit');
    }

    public function follow(): void
    {
        $user = Auth::requireUser();
        $following = Social::toggleFollow((int)$user['id'], (int)$_POST['user_id']);
        $this->json(['following' => $following]);
    }
}
