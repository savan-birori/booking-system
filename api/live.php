<?php
declare(strict_types=1);

session_start();
require __DIR__ . '/storage.php';

$user = chat_require_user();
$payload = json_decode(file_get_contents('php://input'), true) ?: [];
$action = $_GET['action'] ?? ($payload['action'] ?? 'list');

if ($action === 'list') {
    $lives = array_values(array_filter(chat_read_json('lives'), static fn ($live) => ($live['active'] ?? false) === true));
    chat_json_response(['lives' => $lives]);
}

if ($action === 'start') {
    $live = chat_write_json('lives', function (array &$lives) use ($user): array {
        foreach ($lives as &$existing) {
            if (($existing['host_id'] ?? '') === $user['id']) {
                $existing['active'] = false;
            }
        }

        $record = [
            'id' => bin2hex(random_bytes(8)),
            'host_id' => $user['id'],
            'host_name' => $user['username'],
            'active' => true,
            'viewers' => [],
            'created_at' => gmdate(DATE_ATOM),
        ];
        $lives[] = $record;
        return $record;
    });
    chat_json_response(['live' => $live]);
}

if ($action === 'join') {
    $viewerId = $user['id'];
    $join = chat_write_json('lives', function (array &$lives) use ($payload, $viewerId, $user): array {
        foreach ($lives as &$live) {
            if (($live['id'] ?? '') === ($payload['live_id'] ?? '')) {
                $live['viewers'][$viewerId] = [
                    'viewer_id' => $viewerId,
                    'viewer_name' => $user['username'],
                    'offer' => null,
                    'answer' => null,
                    'host_ice' => [],
                    'viewer_ice' => [],
                ];
                return $live['viewers'][$viewerId];
            }
        }
        return [];
    });
    chat_json_response(['viewer' => $join]);
}

if ($action === 'signal') {
    chat_write_json('lives', function (array &$lives) use ($payload, $user): void {
        foreach ($lives as &$live) {
            if (($live['id'] ?? '') !== ($payload['live_id'] ?? '')) {
                continue;
            }

            $viewerId = (string)($payload['viewer_id'] ?? $user['id']);
            if (!isset($live['viewers'][$viewerId])) {
                continue;
            }

            $type = (string)($payload['type'] ?? '');
            if (in_array($type, ['offer', 'answer'], true)) {
                $live['viewers'][$viewerId][$type] = $payload['value'];
            }
            if ($type === 'ice') {
                $key = ($live['host_id'] ?? '') === $user['id'] ? 'host_ice' : 'viewer_ice';
                $live['viewers'][$viewerId][$key][] = $payload['value'];
            }
        }
    });
    chat_json_response(['ok' => true]);
}

if ($action === 'get') {
    foreach (chat_read_json('lives') as $live) {
        if (($live['id'] ?? '') === ($_GET['live_id'] ?? $payload['live_id'] ?? '')) {
            chat_json_response(['live' => $live]);
        }
    }
    chat_json_response(['error' => 'Live not found.'], 404);
}

if ($action === 'stop') {
    chat_write_json('lives', function (array &$lives) use ($payload, $user): void {
        foreach ($lives as &$live) {
            if (($live['id'] ?? '') === ($payload['live_id'] ?? '') && ($live['host_id'] ?? '') === $user['id']) {
                $live['active'] = false;
            }
        }
    });
    chat_json_response(['ok' => true]);
}

chat_json_response(['error' => 'Unknown action.'], 400);
