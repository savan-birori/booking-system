<?php use App\Core\Security; ?>
<aside class="side-nav">
    <a class="brand" href="<?= url('/') ?>">ClipWave</a>
    <a href="<?= url('/') ?>">Home</a>
    <a href="<?= url('/trending') ?>">Trending</a>
    <a href="<?= url('/following') ?>">Following</a>
    <a href="<?= url('/search') ?>">Search</a>
    <?php if ($currentUser): ?>
        <a href="<?= url('/upload') ?>">Upload</a>
        <a href="<?= url('/messages') ?>">Messages</a>
        <a href="<?= url('/u?username=' . $currentUser['username']) ?>">Profile</a>
        <?php if ((bool)$currentUser['is_admin']): ?><a href="<?= url('/admin') ?>">Admin</a><?php endif; ?>
        <form method="post" action="<?= url('/logout') ?>">
            <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
            <button>Logout</button>
        </form>
    <?php else: ?>
        <a href="<?= url('/login') ?>">Login</a>
        <a href="<?= url('/register') ?>">Register</a>
    <?php endif; ?>
    <button class="theme-toggle" type="button" data-theme-toggle>Light</button>
</aside>
