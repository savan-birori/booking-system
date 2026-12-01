<?php
declare(strict_types=1);

session_start();
require __DIR__ . '/storage.php';

$user = chat_require_user();
$payload = json_decode(file_get_contents('php://input'), true) ?: [];
$action = $_GET['action'] ?? ($payload['action'] ?? 'poll');

if ($action === 'poll') {
    $calls = array_values(array_filter(chat_read_json('calls'), static function ($call) use ($user): bool {
        return (($call['to_id'] ?? '') === $user['id'] || ($call['from_id'] ?? '') === $user['id']) && (($call['ended'] ?? false) === false);
    }));
    chat_json_response(['calls' => $calls]);
}

if ($action === 'offer') {
    $call = chat_write_json('calls', function (array &$calls) use ($payload, $user): array {
        $record = [
            'id' => bin2hex(random_bytes(8)),
            'from_id' => $user['id'],
            'from_name' => $user['username'],
            'to_id' => (string)$payload['to_id'],
            'offer' => $payload['offer'],
            'answer' => null,
            'caller_ice' => [],
            'callee_ice' => [],
            'ended' => false,
            'created_at' => gmdate(DATE_ATOM),
        ];
        $calls[] = $record;
        return $record;
    });
    chat_json_response(['call' => $call]);
}

if ($action === 'answer') {
    chat_write_json('calls', function (array &$calls) use ($payload): void {
        foreach ($calls as &$call) {
            if (($call['id'] ?? '') === ($payload['call_id'] ?? '')) {
                $call['answer'] = $payload['answer'];
            }
        }
    });
    chat_json_response(['ok' => true]);
}

if ($action === 'ice') {
    chat_write_json('calls', function (array &$calls) use ($payload, $user): void {
        foreach ($calls as &$call) {
            if (($call['id'] ?? '') === ($payload['call_id'] ?? '')) {
                $key = ($call['from_id'] ?? '') === $user['id'] ? 'caller_ice' : 'callee_ice';
                $call[$key][] = $payload['candidate'];
            }
        }
    });
    chat_json_response(['ok' => true]);
}

if ($action === 'end') {
    chat_write_json('calls', function (array &$calls) use ($payload): void {
        foreach ($calls as &$call) {
            if (($call['id'] ?? '') === ($payload['call_id'] ?? '')) {
                $call['ended'] = true;
            }
        }
    });
    chat_json_response(['ok' => true]);
}

chat_json_response(['error' => 'Unknown action.'], 400);
