<?php
declare(strict_types=1);

const CHAT_DATA_DIR = __DIR__ . '/../data';
const CHAT_MAX_MESSAGES = 200;

function chat_file(string $name): string
{
    return CHAT_DATA_DIR . '/' . $name . '.json';
}

function chat_ensure_storage(): void
{
    if (!is_dir(CHAT_DATA_DIR)) {
        mkdir(CHAT_DATA_DIR, 0775, true);
    }

    foreach (['messages', 'users', 'follows', 'calls', 'lives'] as $name) {
        $file = chat_file($name);
        if (!file_exists($file)) {
            file_put_contents($file, json_encode([]));
        }
    }
}

function chat_clean(string $value, int $limit): string
{
    $value = trim(strip_tags($value));
    if (function_exists('mb_substr')) {
        return mb_substr($value, 0, $limit);
    }

    return substr($value, 0, $limit);
}

function chat_read_json(string $name): array
{
    chat_ensure_storage();
    $handle = fopen(chat_file($name), 'c+');

    if ($handle === false) {
        return [];
    }

    flock($handle, LOCK_SH);
    rewind($handle);
    $contents = stream_get_contents($handle);
    flock($handle, LOCK_UN);
    fclose($handle);

    $data = json_decode($contents ?: '[]', true);
    return is_array($data) ? $data : [];
}

function chat_write_json(string $name, callable $mutate): mixed
{
    chat_ensure_storage();
    $handle = fopen(chat_file($name), 'c+');

    if ($handle === false) {
        throw new RuntimeException('Unable to open storage.');
    }

    flock($handle, LOCK_EX);
    rewind($handle);
    $contents = stream_get_contents($handle);
    $data = json_decode($contents ?: '[]', true);
    $data = is_array($data) ? $data : [];
    $result = $mutate($data);
    rewind($handle);
    ftruncate($handle, 0);
    fwrite($handle, json_encode($data, JSON_PRETTY_PRINT));
    fflush($handle);
    flock($handle, LOCK_UN);
    fclose($handle);

    return $result;
}

function chat_json_response(array $payload, int $status = 200): void
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store');
    echo json_encode($payload);
    exit;
}

function chat_require_user(): array
{
    $user = chat_current_user();
    if (!$user) {
        chat_json_response(['error' => 'Login required.'], 401);
    }

    return $user;
}

function chat_current_user(): ?array
{
    if (empty($_SESSION['user_id'])) {
        return null;
    }

    foreach (chat_read_json('users') as $user) {
        if (($user['id'] ?? '') === $_SESSION['user_id']) {
            return $user;
        }
    }

    return null;
}

function chat_login_user(string $username): array
{
    $username = preg_replace('/[^a-zA-Z0-9_.-]/', '', $username) ?: 'guest';
    $username = chat_clean($username, 32);

    $user = chat_write_json('users', function (array &$users) use ($username): array {
        foreach ($users as &$existing) {
            if (strtolower($existing['username']) === strtolower($username)) {
                $existing['last_seen'] = gmdate(DATE_ATOM);
                return $existing;
            }
        }

        $newUser = [
            'id' => bin2hex(random_bytes(8)),
            'username' => $username,
            'created_at' => gmdate(DATE_ATOM),
            'last_seen' => gmdate(DATE_ATOM),
        ];
        $users[] = $newUser;
        return $newUser;
    });

    $_SESSION['user_id'] = $user['id'];
    return $user;
}

function chat_user_summary(array $viewer): array
{
    $users = chat_read_json('users');
    $follows = chat_read_json('follows');
    $liveSessions = array_values(array_filter(chat_read_json('lives'), static fn ($live) => ($live['active'] ?? false) === true));

    return array_map(static function (array $user) use ($viewer, $follows, $liveSessions): array {
        $following = array_values(array_filter($follows, static fn ($follow) => ($follow['follower_id'] ?? '') === $user['id']));
        $followers = array_values(array_filter($follows, static fn ($follow) => ($follow['followed_id'] ?? '') === $user['id']));
        $isFollowing = count(array_filter($followers, static fn ($follow) => ($follow['follower_id'] ?? '') === $viewer['id'])) > 0;
        $isLive = count(array_filter($liveSessions, static fn ($live) => ($live['host_id'] ?? '') === $user['id'])) > 0;

        return [
            'id' => $user['id'],
            'username' => $user['username'],
            'is_me' => $user['id'] === $viewer['id'],
            'is_following' => $isFollowing,
            'following_count' => count($following),
            'followers_count' => count($followers),
            'is_live' => $isLive,
        ];
    }, $users);
}

function chat_toggle_follow(string $followerId, string $followedId): bool
{
    if ($followerId === $followedId) {
        return false;
    }

    return chat_write_json('follows', function (array &$follows) use ($followerId, $followedId): bool {
        foreach ($follows as $index => $follow) {
            if (($follow['follower_id'] ?? '') === $followerId && ($follow['followed_id'] ?? '') === $followedId) {
                array_splice($follows, $index, 1);
                return false;
            }
        }

        $follows[] = [
            'follower_id' => $followerId,
            'followed_id' => $followedId,
            'created_at' => gmdate(DATE_ATOM),
        ];
        return true;
    });
}

function chat_get_messages_after(int $afterId): array
{
    return array_values(array_filter(
        chat_read_json('messages'),
        static fn (array $message): bool => (int)$message['id'] > $afterId
    ));
}

function chat_add_message(string $message, array $user): array
{
    return chat_write_json('messages', function (array &$messages) use ($message, $user): array {
        $lastMessage = end($messages);
        $nextId = is_array($lastMessage) ? ((int)$lastMessage['id'] + 1) : 1;

        $record = [
            'id' => $nextId,
            'user_id' => $user['id'],
            'name' => $user['username'],
            'message' => chat_clean($message, 500),
            'created_at' => gmdate(DATE_ATOM),
        ];

        $messages[] = $record;
        $messages = array_slice($messages, -CHAT_MAX_MESSAGES);
        return $record;
    });
}
