<?php
declare(strict_types=1);

use App\Core\Auth;
use App\Core\Session;

spl_autoload_register(static function (string $class): void {
    $prefix = 'App\\';
    if (strncmp($class, $prefix, strlen($prefix)) !== 0) {
        return;
    }

    $path = __DIR__ . '/' . str_replace('\\', '/', substr($class, strlen($prefix))) . '.php';
    if (is_file($path)) {
        require $path;
    }
});

$config = require __DIR__ . '/../config/app.php';
date_default_timezone_set($config['timezone']);

Session::start($config['session']);
Auth::boot();

function config(string $key, mixed $default = null): mixed
{
    static $config = null;
    $config ??= require __DIR__ . '/../config/app.php';
    $value = $config;
    foreach (explode('.', $key) as $part) {
        if (!is_array($value) || !array_key_exists($part, $value)) {
            return $default;
        }
        $value = $value[$part];
    }
    return $value;
}

function url(string $path = '/'): string
{
    $base = rtrim((string)config('app_url', ''), '/');
    if ($base === '') {
        $dir = str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'] ?? ''));
        $base = $dir === '/' ? '' : rtrim($dir, '/');
    }
    return $base . '/' . ltrim($path, '/');
}
