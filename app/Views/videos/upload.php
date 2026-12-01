<?php use App\Core\Security; ?>
<section class="panel">
    <h1>Upload video</h1>
    <form method="post" action="<?= url('/upload') ?>" enctype="multipart/form-data" class="form grid-form">
        <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
        <label>MP4 video <input name="video" type="file" accept="video/mp4" required></label>
        <label>Thumbnail <input name="thumbnail" type="file" accept="image/*"></label>
        <label>Caption <textarea name="caption" maxlength="2200" placeholder="Tell the story. Add #hashtags"></textarea></label>
        <label>Privacy <select name="privacy"><option>public</option><option>friends</option><option>private</option></select></label>
        <label>Status <select name="status"><option value="published">Publish now</option><option value="draft">Save draft</option><option value="scheduled">Schedule</option></select></label>
        <label>Schedule at <input name="scheduled_at" type="datetime-local"></label>
        <button class="primary">Upload</button>
    </form>
    <p class="hint">For production compression and generated thumbnails, install FFmpeg and run queued jobs against uploaded MP4 files.</p>
</section>
