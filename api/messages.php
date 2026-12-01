<?php
declare(strict_types=1);

session_start();
require __DIR__ . '/storage.php';

$user = chat_require_user();

try {
    if ($_SERVER['REQUEST_METHOD'] === 'POST') {
        $payload = json_decode(file_get_contents('php://input'), true, 512, JSON_THROW_ON_ERROR);
        $message = trim((string)($payload['message'] ?? ''));

        if ($message === '') {
            chat_json_response(['error' => 'Message is required.'], 422);
        }

        chat_json_response(['messages' => [chat_add_message($message, $user)]]);
    }

    if ($_SERVER['REQUEST_METHOD'] === 'GET') {
        $after = max(0, (int)($_GET['after'] ?? 0));
        chat_json_response(['messages' => chat_get_messages_after($after)]);
    }

    chat_json_response(['error' => 'Method not allowed.'], 405);
} catch (Throwable) {
    chat_json_response(['error' => 'Server error.'], 500);
}
