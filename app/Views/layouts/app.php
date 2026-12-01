<?php
use App\Core\Security;
$csrf = Security::csrfToken();
$title = config('name');
?>
<!doctype html>
<html lang="en" data-theme="dark">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="<?= Security::e($csrf) ?>">
    <title><?= Security::e($title) ?></title>
    <script src="https://cdn.tailwindcss.com"></script>
    <link rel="stylesheet" href="<?= Security::e(url('/public/assets/app.css')) ?>">
</head>
<body>
    <div class="shell">
        <?php require __DIR__ . '/../partials/nav.php'; ?>
        <main class="main">
            <?php if ($flash): ?><div class="flash"><?= Security::e($flash) ?></div><?php endif; ?>
            <?php require __DIR__ . '/../' . $view . '.php'; ?>
        </main>
        <?php require __DIR__ . '/../partials/bottom_nav.php'; ?>
    </div>
    <script>window.CSRF_TOKEN = "<?= Security::e($csrf) ?>"; window.APP_BASE = "<?= Security::e(rtrim(url('/'), '/')) ?>";</script>
    <script src="<?= Security::e(url('/public/assets/app.js')) ?>"></script>
</body>
</html>
