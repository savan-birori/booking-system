<?php
declare(strict_types=1);

namespace App\Core;

final class Jwt
{
    public static function encode(array $payload, int $ttl = 3600): string
    {
        $header = ['typ' => 'JWT', 'alg' => 'HS256'];
        $payload['exp'] = time() + $ttl;
        $segments = [self::b64(json_encode($header)), self::b64(json_encode($payload))];
        $signature = hash_hmac('sha256', implode('.', $segments), (string)config('jwt_secret'), true);
        $segments[] = self::b64($signature);
        return implode('.', $segments);
    }

    public static function decode(string $jwt): ?array
    {
        $parts = explode('.', $jwt);
        if (count($parts) !== 3) {
            return null;
        }
        [$h, $p, $s] = $parts;
        $expected = self::b64(hash_hmac('sha256', "$h.$p", (string)config('jwt_secret'), true));
        if (!hash_equals($expected, $s)) {
            return null;
        }
        $payload = json_decode((string)base64_decode(strtr($p, '-_', '+/')), true);
        return is_array($payload) && ($payload['exp'] ?? 0) >= time() ? $payload : null;
    }

    private static function b64(string $value): string
    {
        return rtrim(strtr(base64_encode($value), '+/', '-_'), '=');
    }
}
