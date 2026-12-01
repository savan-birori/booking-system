<?php use App\Core\Security; ?>
<section class="panel">
    <h1>Manage users</h1>
    <table><tr><th>User</th><th>Email</th><th>Role</th><th>Status</th><th></th></tr>
        <?php foreach ($users as $user): ?>
        <tr>
            <td>@<?= Security::e($user['username']) ?></td><td><?= Security::e($user['email']) ?></td><td><?= $user['is_admin'] ? 'Admin' : 'User' ?></td><td><?= $user['is_banned'] ? 'Banned' : 'Active' ?></td>
            <td><form method="post" action="<?= url('/admin/users/ban') ?>"><input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>"><input type="hidden" name="user_id" value="<?= (int)$user['id'] ?>"><input type="hidden" name="banned" value="<?= $user['is_banned'] ? '0' : '1' ?>"><button><?= $user['is_banned'] ? 'Unban' : 'Ban' ?></button></form></td>
        </tr>
        <?php endforeach; ?>
    </table>
</section>
