<?php use App\Core\Security; ?>
<section class="panel">
    <h1>Edit video</h1>
    <form method="post" action="<?= url('/video/update') ?>" class="form">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <input type="hidden" name="id" value="<?= (int)$video['id'] ?>">
        <label>Caption <textarea name="caption"><?= Security::e($video['caption']) ?></textarea></label>
        <label>Privacy <select name="privacy"><option <?= $video['privacy']==='public'?'selected':'' ?>>public</option><option <?= $video['privacy']==='friends'?'selected':'' ?>>friends</option><option <?= $video['privacy']==='private'?'selected':'' ?>>private</option></select></label>
        <label>Status <select name="status"><option value="published">published</option><option value="draft">draft</option><option value="scheduled">scheduled</option></select></label>
        <label>Schedule at <input name="scheduled_at" type="datetime-local" value="<?= Security::e($video['scheduled_at']) ?>"></label>
        <button class="primary">Save</button>
    </form>
    <form method="post" action="<?= url('/video/delete') ?>">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <input type="hidden" name="id" value="<?= (int)$video['id'] ?>">
        <button class="danger">Delete video</button>
    </form>
</section>
