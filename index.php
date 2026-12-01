<?php
declare(strict_types=1);

require __DIR__ . '/app/bootstrap.php';

use App\Core\Router;
use App\Controllers\SalonController;
use App\Controllers\PublicBookingController;

$router = new Router();

$router->get('/', [SalonController::class, 'index']);
$router->get('/salon', [SalonController::class, 'index']);
$router->post('/salon/register', [SalonController::class, 'register']);
$router->post('/salon/login', [SalonController::class, 'login']);
$router->post('/salon/logout', [SalonController::class, 'logout']);
$router->post('/salon/services', [SalonController::class, 'saveService']);
$router->post('/salon/team', [SalonController::class, 'saveWorker']);
$router->post('/salon/bookings/status', [SalonController::class, 'bookingStatus']);
$router->post('/salon/media', [SalonController::class, 'uploadMedia']);
$router->get('/book', [PublicBookingController::class, 'show']);
$router->post('/book', [PublicBookingController::class, 'create']);

$path = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH) ?: '/';
$basePath = rtrim(str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'] ?? '')), '/');
if ($basePath && $basePath !== '/' && str_starts_with($path, $basePath)) {
    $path = substr($path, strlen($basePath)) ?: '/';
}
$router->dispatch($_SERVER['REQUEST_METHOD'], $path);
