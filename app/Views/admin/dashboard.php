<section class="panel">
    <h1>Admin dashboard</h1>
    <div class="metric-grid">
        <?php foreach ($stats as $key => $value): if ($key === 'trending') continue; ?>
            <div class="metric"><span><?= ucwords(str_replace('_', ' ', $key)) ?></span><b><?= is_numeric($value) ? number_format((float)$value) : $value ?></b></div>
        <?php endforeach; ?>
    </div>
    <h2>Trending videos</h2>
    <div class="rows"><?php foreach ($stats['trending'] as $video): ?><div class="row"><?= htmlspecialchars($video['caption']) ?> · <?= (int)$video['views_count'] ?> views</div><?php endforeach; ?></div>
</section>
