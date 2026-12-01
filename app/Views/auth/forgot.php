<?php use App\Core\Security; ?>
<section class="auth-card">
    <h1>Reset password</h1>
    <form method="post" action="<?= url('/forgot-password') ?>" class="form">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <label>Email <input name="email" type="email" required></label>
        <button class="primary">Send reset link</button>
    </form>
</section>
