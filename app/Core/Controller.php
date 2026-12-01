<?php
declare(strict_types=1);

namespace App\Core;

abstract class Controller
{
    protected function view(string $view, array $data = []): void
    {
        extract($data, EXTR_SKIP);
        $currentUser = Auth::user();
        $flash = Session::flash('status');
        require __DIR__ . '/../Views/layouts/app.php';
    }

    protected function json(array $data, int $status = 200): void
    {
        http_response_code($status);
        header('Content-Type: application/json');
        echo json_encode($data, JSON_THROW_ON_ERROR);
    }

    protected function redirect(string $to): void
    {
        header('Location: ' . (str_starts_with($to, '/') ? url($to) : $to));
        exit;
    }
}
