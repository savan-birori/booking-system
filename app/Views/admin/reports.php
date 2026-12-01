<?php use App\Core\Security; ?>
<section class="panel">
    <h1>Reports</h1>
    <div class="rows">
        <?php foreach ($reports as $report): ?>
            <article class="row">
                <b><?= Security::e($report['reason']) ?></b> by @<?= Security::e($report['reporter']) ?>
                <p><?= Security::e($report['details']) ?></p>
                <form method="post" action="<?= url('/admin/reports/resolve') ?>"><input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>"><input type="hidden" name="report_id" value="<?= (int)$report['id'] ?>"><select name="status"><option>reviewing</option><option>approved</option><option>rejected</option></select><button>Update</button></form>
            </article>
        <?php endforeach; ?>
    </div>
</section>
