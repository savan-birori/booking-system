<?php use App\Core\Security; ?>
<section class="auth-card">
    <h1>Choose new password</h1>
    <form method="post" action="<?= url('/reset-password') ?>" class="form">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <input type="hidden" name="token" value="<?= Security::e($_GET['token'] ?? '') ?>">
        <label>New password <input name="password" type="password" minlength="8" required></label>
        <button class="primary">Reset password</button>
    </form>
</section>
