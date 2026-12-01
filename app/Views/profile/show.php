<?php use App\Core\Security; ?>
<section class="profile">
    <div class="cover" style="background-image:url('<?= Security::e(url($profile['cover_photo'] ?: 'public/assets/cover.svg')) ?>')"></div>
    <div class="profile-head">
        <img src="<?= Security::e(url($profile['avatar'] ?: 'public/assets/avatar.svg')) ?>" alt="">
        <div>
            <h1>@<?= Security::e($profile['username']) ?></h1>
            <p><?= Security::e($profile['bio'] ?: 'No bio yet.') ?></p>
            <div class="stats"><b><?= $stats['followers'] ?></b> followers <b><?= $stats['following'] ?></b> following <b><?= $stats['likes'] ?></b> likes</div>
        </div>
        <?php if ($currentUser && (int)$currentUser['id'] === (int)$profile['id']): ?>
            <a class="button" href="<?= url('/profile/edit') ?>">Edit profile</a>
        <?php elseif ($currentUser): ?>
            <form method="post" action="<?= url('/follow') ?>">
                <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
                <input type="hidden" name="user_id" value="<?= (int)$profile['id'] ?>">
                <button class="primary"><?= $isFollowing ? 'Following' : 'Follow' ?></button>
            </form>
            <a class="button" href="<?= url('/messages?user=' . (int)$profile['id']) ?>">Message</a>
        <?php endif; ?>
    </div>
    <h2>Videos</h2>
    <div class="video-grid">
        <?php foreach ($videos as $video): ?>
            <a href="<?= url('/video/edit?id=' . (int)$video['id']) ?>" class="tile">
                <img src="<?= Security::e(url($video['thumbnail_path'] ?: 'public/assets/placeholder.svg')) ?>" alt="">
                <span><?= (int)$video['views_count'] ?> views</span>
            </a>
        <?php endforeach; ?>
    </div>
    <?php if ($saved): ?>
        <h2>Saved</h2>
        <div class="video-grid">
            <?php foreach ($saved as $video): ?><div class="tile"><img src="<?= Security::e(url($video['thumbnail_path'] ?: 'public/assets/placeholder.svg')) ?>" alt=""></div><?php endforeach; ?>
        </div>
    <?php endif; ?>
</section>
