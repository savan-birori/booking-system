<?php
declare(strict_types=1);

session_start();
require __DIR__ . '/storage.php';

$user = chat_require_user();
chat_json_response(['users' => chat_user_summary($user), 'me' => $user]);
