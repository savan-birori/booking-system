<?php
declare(strict_types=1);

namespace App\Models;

use App\Core\Security;

final class User extends BaseModel
{
    public static function create(array $data): int
    {
        $stmt = self::db()->prepare(
            'INSERT INTO users (name, username, email, password_hash, verification_token, created_at)
             VALUES (:name, :username, :email, :password_hash, :verification_token, NOW())'
        );
        $stmt->execute([
            'name' => $data['name'],
            'username' => $data['username'],
            'email' => $data['email'],
            'password_hash' => password_hash($data['password'], PASSWORD_DEFAULT),
            'verification_token' => bin2hex(random_bytes(24)),
        ]);
        return (int)self::db()->lastInsertId();
    }

    public static function find(int $id): ?array
    {
        $stmt = self::db()->prepare('SELECT * FROM users WHERE id = :id LIMIT 1');
        $stmt->execute(['id' => $id]);
        return $stmt->fetch() ?: null;
    }

    public static function findByEmail(string $email): ?array
    {
        $stmt = self::db()->prepare('SELECT * FROM users WHERE email = :email LIMIT 1');
        $stmt->execute(['email' => strtolower($email)]);
        return $stmt->fetch() ?: null;
    }

    public static function findByUsername(string $username): ?array
    {
        $stmt = self::db()->prepare('SELECT * FROM users WHERE username = :username LIMIT 1');
        $stmt->execute(['username' => $username]);
        return $stmt->fetch() ?: null;
    }

    public static function verify(string $token): bool
    {
        $stmt = self::db()->prepare('UPDATE users SET email_verified_at = NOW(), verification_token = NULL WHERE verification_token = :token');
        $stmt->execute(['token' => $token]);
        return $stmt->rowCount() > 0;
    }

    public static function setResetToken(string $email): ?string
    {
        $token = bin2hex(random_bytes(24));
        $stmt = self::db()->prepare('UPDATE users SET reset_token = :token, reset_expires_at = DATE_ADD(NOW(), INTERVAL 1 HOUR) WHERE email = :email');
        $stmt->execute(['token' => $token, 'email' => strtolower($email)]);
        return $stmt->rowCount() ? $token : null;
    }

    public static function resetPassword(string $token, string $password): bool
    {
        $stmt = self::db()->prepare(
            'UPDATE users SET password_hash = :hash, reset_token = NULL, reset_expires_at = NULL
             WHERE reset_token = :token AND reset_expires_at > NOW()'
        );
        $stmt->execute(['hash' => password_hash($password, PASSWORD_DEFAULT), 'token' => $token]);
        return $stmt->rowCount() > 0;
    }

    public static function updateProfile(int $id, array $data): void
    {
        $stmt = self::db()->prepare(
            'UPDATE users SET name = :name, username = :username, bio = :bio, avatar = COALESCE(:avatar, avatar),
             cover_photo = COALESCE(:cover_photo, cover_photo), updated_at = NOW() WHERE id = :id'
        );
        $stmt->execute([
            'id' => $id,
            'name' => $data['name'],
            'username' => Security::slug($data['username']),
            'bio' => $data['bio'],
            'avatar' => $data['avatar'],
            'cover_photo' => $data['cover_photo'],
        ]);
    }

    public static function changePassword(int $id, string $password): void
    {
        $stmt = self::db()->prepare('UPDATE users SET password_hash = :hash WHERE id = :id');
        $stmt->execute(['hash' => password_hash($password, PASSWORD_DEFAULT), 'id' => $id]);
    }

    public static function search(string $query): array
    {
        $stmt = self::db()->prepare(
            'SELECT id, name, username, avatar, bio FROM users
             WHERE name LIKE :q OR username LIKE :q ORDER BY followers_count DESC LIMIT 20'
        );
        $stmt->execute(['q' => '%' . $query . '%']);
        return $stmt->fetchAll();
    }

    public static function allForAdmin(): array
    {
        return self::db()->query('SELECT id, name, username, email, is_banned, is_admin, created_at FROM users ORDER BY created_at DESC LIMIT 200')->fetchAll();
    }

    public static function setBan(int $id, bool $banned): void
    {
        $stmt = self::db()->prepare('UPDATE users SET is_banned = :banned WHERE id = :id');
        $stmt->execute(['banned' => $banned ? 1 : 0, 'id' => $id]);
    }
}
