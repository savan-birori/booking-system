<?php
declare(strict_types=1);

namespace App\Core;

final class Security
{
    public static function e(?string $value): string
    {
        return htmlspecialchars((string)$value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
    }

    public static function csrfToken(): string
    {
        if (empty($_SESSION['_csrf'])) {
            $_SESSION['_csrf'] = bin2hex(random_bytes(32));
        }
        return $_SESSION['_csrf'];
    }

    public static function verifyCsrf(): void
    {
        $token = $_POST['_csrf'] ?? $_SERVER['HTTP_X_CSRF_TOKEN'] ?? '';
        if (!hash_equals($_SESSION['_csrf'] ?? '', (string)$token)) {
            http_response_code(419);
            exit('Invalid CSRF token.');
        }
    }

    public static function slug(string $value): string
    {
        $value = strtolower(trim(preg_replace('/[^a-zA-Z0-9]+/', '-', $value), '-'));
        return $value ?: bin2hex(random_bytes(4));
    }

    public static function uniqueFilename(string $original): string
    {
        $ext = strtolower(pathinfo($original, PATHINFO_EXTENSION));
        return bin2hex(random_bytes(18)) . ($ext ? '.' . $ext : '');
    }

    public static function rateLimit(string $key): void
    {
        $window = (int)config('rate_limit.window_seconds', 60);
        $max = (int)config('rate_limit.max_requests', 90);
        $now = time();
        $_SESSION['_rate'][$key] ??= ['reset' => $now + $window, 'hits' => 0];
        if ($_SESSION['_rate'][$key]['reset'] < $now) {
            $_SESSION['_rate'][$key] = ['reset' => $now + $window, 'hits' => 0];
        }
        $_SESSION['_rate'][$key]['hits']++;
        if ($_SESSION['_rate'][$key]['hits'] > $max) {
            http_response_code(429);
            exit('Too many requests. Please slow down.');
        }
    }
}
