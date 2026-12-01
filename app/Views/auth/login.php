<?php use App\Core\Security; ?>
<section class="auth-card">
    <h1>Welcome back</h1>
    <p>Sign in to your short-video studio.</p>
    <form method="post" action="<?= url('/login') ?>" class="form">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <label>Email <input name="email" type="email" required></label>
        <label>Password <input name="password" type="password" required></label>
        <button class="primary">Login</button>
        <a href="<?= url('/forgot-password') ?>">Forgot password?</a>
    </form>
</section>
