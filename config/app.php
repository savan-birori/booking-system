<?php
declare(strict_types=1);

return [
    'name' => 'Studio Salon Booking',
    'app_url' => '',
    'timezone' => 'Africa/Nairobi',
    'jwt_secret' => 'change-this-secret-in-production',
    'database' => [
        'host' => '127.0.0.1',
        'port' => '3306',
        'name' => 'salon_booking',
        'user' => 'root',
        'password' => '',
        'charset' => 'utf8mb4',
    ],
    'uploads' => [
        'disk' => __DIR__ . '/../public/uploads',
        'public_path' => 'public/uploads',
        'max_video_mb' => 120,
        'cloudinary_url' => '',
    ],
    'session' => [
        'name' => 'studio_salon_session',
        'secure' => false,
        'httponly' => true,
        'samesite' => 'Lax',
    ],
    'mail' => [
        'from' => 'no-reply@clipwave.local',
        'log_file' => __DIR__ . '/../data/mail.log',
    ],
    'rate_limit' => [
        'window_seconds' => 60,
        'max_requests' => 90,
    ],
];
