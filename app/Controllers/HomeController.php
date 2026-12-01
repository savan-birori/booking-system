<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\Auth;
use App\Core\Controller;
use App\Models\Hashtag;
use App\Models\Social;
use App\Models\Video;

final class HomeController extends Controller
{
    public function index(): void
    {
        $user = Auth::user();
        $this->view('home/feed', [
            'mode' => 'home',
            'videos' => Video::feed(Auth::id(), 'home'),
            'hashtags' => Hashtag::trending(),
            'suggestions' => $user ? Social::suggestions((int)$user['id']) : [],
        ]);
    }

    public function trending(): void
    {
        $this->view('home/feed', ['mode' => 'trending', 'videos' => Video::feed(Auth::id(), 'trending'), 'hashtags' => Hashtag::trending(), 'suggestions' => []]);
    }

    public function following(): void
    {
        Auth::requireUser();
        $this->view('home/feed', ['mode' => 'following', 'videos' => Video::feed(Auth::id(), 'following'), 'hashtags' => Hashtag::trending(), 'suggestions' => []]);
    }
}
