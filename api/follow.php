<?php
declare(strict_types=1);

session_start();
require __DIR__ . '/storage.php';

$user = chat_require_user();
$payload = json_decode(file_get_contents('php://input'), true) ?: [];
$targetId = (string)($payload['user_id'] ?? '');

if ($targetId === '') {
    chat_json_response(['error' => 'User id required.'], 422);
}

$following = chat_toggle_follow($user['id'], $targetId);
chat_json_response(['following' => $following, 'users' => chat_user_summary($user)]);
