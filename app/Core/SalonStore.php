<?php
declare(strict_types=1);

namespace App\Core;

use PDO;

final class SalonStore
{
    private static bool $ready = false;

    public static function db(): PDO
    {
        $pdo = Database::pdo();
        if (!self::$ready) {
            $statements = [
                "CREATE TABLE IF NOT EXISTS salons (id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, name VARCHAR(150) NOT NULL, slug VARCHAR(170) NOT NULL UNIQUE, email VARCHAR(190) NOT NULL UNIQUE, phone VARCHAR(40) NULL, address VARCHAR(255) NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS salon_admins (id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, salon_id BIGINT UNSIGNED NOT NULL, name VARCHAR(120) NOT NULL, email VARCHAR(190) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, CONSTRAINT fk_salon_admin_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS salon_services (id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, salon_id BIGINT UNSIGNED NOT NULL, name VARCHAR(150) NOT NULL, description VARCHAR(500) NULL, duration INT UNSIGNED NOT NULL DEFAULT 30, price DECIMAL(10,2) NOT NULL DEFAULT 0, active TINYINT(1) NOT NULL DEFAULT 1, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_salon_services (salon_id,active), CONSTRAINT fk_salon_service_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS salon_workers (id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, salon_id BIGINT UNSIGNED NOT NULL, name VARCHAR(120) NOT NULL, role VARCHAR(120) NULL, available TINYINT(1) NOT NULL DEFAULT 1, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_salon_workers (salon_id,available), CONSTRAINT fk_salon_worker_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS salon_appointments (id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, salon_id BIGINT UNSIGNED NOT NULL, service_id BIGINT UNSIGNED NOT NULL, worker_id BIGINT UNSIGNED NOT NULL, client_name VARCHAR(120) NOT NULL, client_email VARCHAR(190) NOT NULL, client_phone VARCHAR(40) NULL, starts_at DATETIME NOT NULL, notes VARCHAR(1000) NULL, status ENUM('pending','confirmed','checked_in','completed','cancelled') NOT NULL DEFAULT 'pending', created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_salon_appointments (salon_id,starts_at,status), CONSTRAINT fk_salon_appointment_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE, CONSTRAINT fk_salon_appointment_service FOREIGN KEY (service_id) REFERENCES salon_services(id), CONSTRAINT fk_salon_appointment_worker FOREIGN KEY (worker_id) REFERENCES salon_workers(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS salon_media (id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, salon_id BIGINT UNSIGNED NOT NULL, file_path VARCHAR(255) NOT NULL, media_type ENUM('image','video') NOT NULL, caption VARCHAR(300) NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_salon_media (salon_id,created_at), CONSTRAINT fk_salon_media_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
            ];
            foreach ($statements as $sql) $pdo->exec($sql);
            self::$ready = true;
        }
        return $pdo;
    }

    public static function admin(): ?array
    {
        if (empty($_SESSION['salon_admin_id']) || empty($_SESSION['salon_id'])) return null;
        return ['id'=>(int)$_SESSION['salon_admin_id'], 'salon_id'=>(int)$_SESSION['salon_id'], 'name'=>(string)($_SESSION['salon_admin_name'] ?? ''), 'salon_name'=>(string)($_SESSION['salon_name'] ?? '')];
    }
}
