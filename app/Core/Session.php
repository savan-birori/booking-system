<?php
declare(strict_types=1);

namespace App\Core;

final class Session
{
    public static function start(array $options): void
    {
        if (session_status() === PHP_SESSION_ACTIVE) {
            return;
        }

        session_name($options['name']);
        session_set_cookie_params([
            'lifetime' => 0,
            'path' => '/',
            'secure' => (bool)$options['secure'],
            'httponly' => (bool)$options['httponly'],
            'samesite' => $options['samesite'],
        ]);
        ini_set('session.use_strict_mode', '1');
        session_start();
    }

    public static function flash(string $key, ?string $value = null): ?string
    {
        if ($value !== null) {
            $_SESSION['_flash'][$key] = $value;
            return null;
        }
        $message = $_SESSION['_flash'][$key] ?? null;
        unset($_SESSION['_flash'][$key]);
        return $message;
    }
}
