<?php use App\Core\Security; ?>
<section class="messages-page">
    <aside class="conversation-list">
        <h1>Messages</h1>
        <?php foreach ($conversations as $conversation): ?>
            <a class="creator-row" href="<?= url('/messages?user=' . (int)$conversation['id']) ?>"><img src="<?= Security::e(url($conversation['avatar'] ?: 'public/assets/avatar.svg')) ?>" alt=""><span>@<?= Security::e($conversation['username']) ?></span></a>
        <?php endforeach; ?>
    </aside>
    <div class="thread">
        <?php if ($other): ?>
            <h2>@<?= Security::e($other['username']) ?></h2>
            <div class="bubbles">
                <?php foreach ($thread as $message): ?>
                    <div class="bubble <?= (int)$message['sender_id'] === (int)$currentUser['id'] ? 'mine' : '' ?>">
                        <p><?= Security::e($message['body']) ?></p>
                        <?php if ($message['media_path']): ?><a href="<?= Security::e(url($message['media_path'])) ?>">Attachment</a><?php endif; ?>
                        <small><?= $message['read_at'] ? 'Read' : 'Sent' ?></small>
                    </div>
                <?php endforeach; ?>
            </div>
            <form method="post" action="<?= url('/messages/send') ?>" enctype="multipart/form-data" class="composer">
                <input type="hidden" name="_csrf" value="<?= Security::e($csrf) ?>">
                <input type="hidden" name="receiver_id" value="<?= (int)$other['id'] ?>">
                <input name="body" placeholder="Message with emoji support 😊">
                <input name="media" type="file" accept="image/*,video/mp4">
                <button class="primary">Send</button>
            </form>
        <?php else: ?>
            <div class="empty">Choose a conversation from a creator profile.</div>
        <?php endif; ?>
    </div>
</section>
