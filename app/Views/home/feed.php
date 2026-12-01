<?php use App\Core\Security; ?>
<section class="feed-layout">
    <div class="video-feed" data-feed data-mode="<?= Security::e($mode) ?>">
        <?php foreach ($videos as $video): ?>
            <article class="video-card" data-video-id="<?= (int)$video['id'] ?>">
                <video src="<?= Security::e(url($video['video_path'])) ?>" poster="<?= Security::e(url($video['thumbnail_path'] ?: 'public/assets/placeholder.svg')) ?>" playsinline loop preload="metadata"></video>
                <div class="video-overlay">
                    <a href="<?= Security::e(url('/u?username=' . $video['username'])) ?>" class="creator">@<?= Security::e($video['username']) ?></a>
                    <p><?= Security::e($video['caption']) ?></p>
                </div>
                <div class="video-actions">
                    <button data-like class="<?= $video['liked'] ? 'active' : '' ?>">♥<span><?= (int)$video['likes_count'] ?></span></button>
                    <button data-comment>☰<span><?= (int)$video['comments_count'] ?></span></button>
                    <button data-save class="<?= $video['saved'] ? 'active' : '' ?>">★</button>
                    <button data-share>↗</button>
                    <button data-report>!</button>
                </div>
            </article>
        <?php endforeach; ?>
        <?php if (!$videos): ?><div class="empty">No videos yet. Upload the first one.</div><?php endif; ?>
    </div>
    <aside class="discovery">
        <h2>Trending tags</h2>
        <div class="tags"><?php foreach ($hashtags as $tag): ?><a href="<?= Security::e(url('/search?q=%23' . $tag['name'])) ?>">#<?= Security::e($tag['name']) ?></a><?php endforeach; ?></div>
        <?php if ($suggestions): ?>
            <h2>Suggested creators</h2>
            <?php foreach ($suggestions as $creator): ?>
                <a class="creator-row" href="<?= Security::e(url('/u?username=' . $creator['username'])) ?>">
                    <img src="<?= Security::e(url($creator['avatar'] ?: 'public/assets/avatar.svg')) ?>" alt="">
                    <span>@<?= Security::e($creator['username']) ?></span>
                </a>
            <?php endforeach; ?>
        <?php endif; ?>
    </aside>
</section>
