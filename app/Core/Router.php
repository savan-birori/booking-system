<?php
declare(strict_types=1);

namespace App\Core;

final class Router
{
    private array $routes = [];

    public function get(string $path, array $handler): void
    {
        $this->routes['GET'][$path] = $handler;
    }

    public function post(string $path, array $handler): void
    {
        $this->routes['POST'][$path] = $handler;
    }

    public function dispatch(string $method, string $path): void
    {
        Security::rateLimit($_SERVER['REMOTE_ADDR'] ?? 'local');
        $path = rtrim($path, '/') ?: '/';
        $handler = $this->routes[$method][$path] ?? null;
        if (!$handler) {
            http_response_code(404);
            exit('404 Not Found');
        }
        if ($method === 'POST') {
            Security::verifyCsrf();
        }
        [$class, $action] = $handler;
        (new $class())->$action();
    }
}
