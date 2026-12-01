<?php
declare(strict_types=1);

namespace App\Core;

use App\Models\User;

final class Auth
{
    private static ?array $user = null;

    public static function boot(): void
    {
        if (!empty($_SESSION['user_id'])) {
            self::$user = User::find((int)$_SESSION['user_id']);
            return;
        }

        $header = $_SERVER['HTTP_AUTHORIZATION'] ?? '';
        if (str_starts_with($header, 'Bearer ')) {
            $payload = Jwt::decode(trim(substr($header, 7)));
            if ($payload && !empty($payload['sub'])) {
                self::$user = User::find((int)$payload['sub']);
            }
        }
    }

    public static function user(): ?array
    {
        return self::$user;
    }

    public static function id(): ?int
    {
        return self::$user ? (int)self::$user['id'] : null;
    }

    public static function login(array $user): void
    {
        session_regenerate_id(true);
        $_SESSION['user_id'] = (int)$user['id'];
        self::$user = $user;
    }

    public static function logout(): void
    {
        $_SESSION = [];
        session_destroy();
        self::$user = null;
    }

    public static function requireUser(): array
    {
        if (!self::$user) {
            header('Location: ' . url('/login'));
            exit;
        }
        return self::$user;
    }

    public static function requireAdmin(): array
    {
        $user = self::requireUser();
        if (!(bool)($user['is_admin'] ?? false)) {
            http_response_code(403);
            exit('Forbidden');
        }
        return $user;
    }
}
