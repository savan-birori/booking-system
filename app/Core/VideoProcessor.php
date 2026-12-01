<?php
declare(strict_types=1);

namespace App\Core;

final class VideoProcessor
{
    public static function process(string $videoPath, ?string $thumbnailPath): array
    {
        $result = ['video_path' => $videoPath, 'thumbnail_path' => $thumbnailPath, 'duration_seconds' => 0];
        $ffmpeg = self::command('ffmpeg');
        $ffprobe = self::command('ffprobe');
        if (!$ffmpeg || !$ffprobe) {
            return $result;
        }

        $publicRoot = realpath(__DIR__ . '/../../') ?: dirname(__DIR__, 2);
        $source = $publicRoot . DIRECTORY_SEPARATOR . str_replace('/', DIRECTORY_SEPARATOR, $videoPath);
        if (!is_file($source)) {
            return $result;
        }

        $duration = trim((string)shell_exec($ffprobe . ' -v error -show_entries format=duration -of default=nw=1:nk=1 ' . escapeshellarg($source)));
        $result['duration_seconds'] = (int)round((float)$duration);

        $compressed = preg_replace('/\.mp4$/i', '-compressed.mp4', $source) ?: $source;
        $cmd = $ffmpeg . ' -y -i ' . escapeshellarg($source) . ' -vf scale=-2:1280 -c:v libx264 -preset veryfast -crf 28 -c:a aac -b:a 128k ' . escapeshellarg($compressed) . ' 2>NUL';
        shell_exec($cmd);
        if (is_file($compressed) && filesize($compressed) > 0) {
            $result['video_path'] = str_replace('\\', '/', substr($compressed, strlen($publicRoot) + 1));
        }

        if (!$thumbnailPath) {
            $thumb = preg_replace('/\.mp4$/i', '.jpg', str_replace(DIRECTORY_SEPARATOR . 'videos' . DIRECTORY_SEPARATOR, DIRECTORY_SEPARATOR . 'thumbnails' . DIRECTORY_SEPARATOR, $source)) ?: '';
            if ($thumb) {
                shell_exec($ffmpeg . ' -y -ss 00:00:01 -i ' . escapeshellarg($source) . ' -frames:v 1 -q:v 3 ' . escapeshellarg($thumb) . ' 2>NUL');
                if (is_file($thumb)) {
                    $result['thumbnail_path'] = str_replace('\\', '/', substr($thumb, strlen($publicRoot) + 1));
                }
            }
        }

        return $result;
    }

    private static function command(string $name): ?string
    {
        $output = trim((string)shell_exec(PHP_OS_FAMILY === 'Windows' ? "where {$name}" : "command -v {$name}"));
        $first = strtok($output, PHP_EOL);
        return $first ? escapeshellarg($first) : null;
    }
}
