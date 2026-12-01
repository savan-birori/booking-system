<?php use App\Core\Security; ?>
<section class="auth-card">
    <h1>Create account</h1>
    <p>Join creators, friends, and live conversations.</p>
    <form method="post" action="<?= url('/register') ?>" class="form">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <label>Name <input name="name" required maxlength="120"></label>
        <label>Username <input name="username" required maxlength="32"></label>
        <label>Email <input name="email" type="email" required></label>
        <label>Password <input name="password" type="password" minlength="8" required></label>
        <button class="primary">Register</button>
    </form>
</section>
