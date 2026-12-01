<?php
declare(strict_types=1);

namespace App\Core;

final class Uploader
{
    public static function image(array $file, string $folder): ?string
    {
        return self::store($file, $folder, ['image/jpeg', 'image/png', 'image/webp', 'image/gif'], 8);
    }

    public static function video(array $file, string $folder = 'videos'): ?string
    {
        return self::store($file, $folder, ['video/mp4'], (int)config('uploads.max_video_mb', 120));
    }

    private static function store(array $file, string $folder, array $mimes, int $maxMb): ?string
    {
        if (($file['error'] ?? UPLOAD_ERR_NO_FILE) === UPLOAD_ERR_NO_FILE) {
            return null;
        }
        if (($file['error'] ?? UPLOAD_ERR_OK) !== UPLOAD_ERR_OK) {
            throw new \RuntimeException('Upload failed.');
        }
        if (($file['size'] ?? 0) > $maxMb * 1024 * 1024) {
            throw new \RuntimeException("File must be {$maxMb}MB or smaller.");
        }
        $mime = mime_content_type($file['tmp_name']);
        if (!in_array($mime, $mimes, true)) {
            throw new \RuntimeException('Unsupported file type.');
        }
        $name = Security::uniqueFilename((string)$file['name']);
        $targetDir = rtrim((string)config('uploads.disk'), DIRECTORY_SEPARATOR) . DIRECTORY_SEPARATOR . $folder;
        if (!is_dir($targetDir)) {
            mkdir($targetDir, 0775, true);
        }
        if (!move_uploaded_file($file['tmp_name'], $targetDir . DIRECTORY_SEPARATOR . $name)) {
            throw new \RuntimeException('Could not save upload.');
        }
        return trim((string)config('uploads.public_path'), '/') . '/' . $folder . '/' . $name;
    }
}
