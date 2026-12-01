<?php use App\Core\Security; ?>
<section class="panel">
    <h1>Search</h1>
    <form class="searchbar" action="<?= url('/search') ?>">
        <input name="q" value="<?= Security::e($q) ?>" data-live-search placeholder="Search users, videos, hashtags">
        <button>Search</button>
    </form>
    <div class="live-results" data-live-results></div>
    <h2>Users</h2>
    <div class="rows">
        <?php foreach ($users as $user): ?>
            <a class="creator-row" href="<?= Security::e(url('/u?username=' . $user['username'])) ?>"><img src="<?= Security::e(url($user['avatar'] ?: 'public/assets/avatar.svg')) ?>" alt=""><span>@<?= Security::e($user['username']) ?></span></a>
        <?php endforeach; ?>
    </div>
    <h2>Hashtags</h2>
    <div class="tags"><?php foreach ($hashtags as $tag): ?><a href="<?= Security::e(url('/search?q=%23' . $tag['name'])) ?>">#<?= Security::e($tag['name']) ?></a><?php endforeach; ?></div>
    <h2>Videos</h2>
    <div class="video-grid">
        <?php foreach ($videos as $video): ?><div class="tile"><img src="<?= Security::e(url($video['thumbnail_path'] ?: 'public/assets/placeholder.svg')) ?>" alt=""><span><?= Security::e($video['caption']) ?></span></div><?php endforeach; ?>
    </div>
</section>
