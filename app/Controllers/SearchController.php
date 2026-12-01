<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\Controller;
use App\Models\Hashtag;
use App\Models\User;
use App\Models\Video;

final class SearchController extends Controller
{
    public function index(): void
    {
        $q = trim((string)($_GET['q'] ?? ''));
        $this->view('search/index', [
            'q' => $q,
            'users' => $q ? User::search($q) : [],
            'videos' => $q ? Video::search($q) : [],
            'hashtags' => $q ? Hashtag::search($q) : Hashtag::trending(),
        ]);
    }
}
