<?php
declare(strict_types=1);

session_start();
require __DIR__ . '/storage.php';

$user = chat_current_user();
if (!$user) {
    http_response_code(401);
    exit;
}

header('Content-Type: text/event-stream');
header('Cache-Control: no-cache');
header('Connection: keep-alive');
header('X-Accel-Buffering: no');

$lastId = max(0, (int)($_GET['after'] ?? 0));
$startedAt = time();

while (time() - $startedAt < 25) {
    $messages = chat_get_messages_after($lastId);

    if ($messages !== []) {
        foreach ($messages as $message) {
            $lastId = max($lastId, (int)$message['id']);
        }

        echo "event: messages\n";
        echo 'data: ' . json_encode(['messages' => $messages]) . "\n\n";
    } else {
        echo ": heartbeat\n\n";
    }

    if (ob_get_level() > 0) {
        ob_flush();
    }
    flush();
    sleep(1);
}
