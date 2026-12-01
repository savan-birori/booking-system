<?php use App\Core\Security; ?>
<section class="panel">
    <h1>Edit profile</h1>
    <form method="post" action="<?= url('/profile/update') ?>" enctype="multipart/form-data" class="form grid-form">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <label>Name <input name="name" value="<?= Security::e($profile['name']) ?>" required></label>
        <label>Username <input name="username" value="<?= Security::e($profile['username']) ?>" required></label>
        <label>Bio <textarea name="bio"><?= Security::e($profile['bio']) ?></textarea></label>
        <label>Avatar <input name="avatar" type="file" accept="image/*"></label>
        <label>Cover photo <input name="cover_photo" type="file" accept="image/*"></label>
        <button class="primary">Save profile</button>
    </form>
    <h2>Change password</h2>
    <form method="post" action="<?= url('/change-password') ?>" class="form">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <label>Current password <input name="current_password" type="password" required></label>
        <label>New password <input name="password" type="password" minlength="8" required></label>
        <button>Change password</button>
    </form>
</section>
