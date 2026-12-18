-- V5: 修复演示视频笔记外链失效（Google Storage HTTP 403）为本地 Nginx 托管的高清 H.264 MP4
UPDATE t_note
SET image_urls = REPLACE(
    image_urls,
    'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4',
    '/media/sunset-ocean.mp4'
)
WHERE image_urls LIKE '%ForBiggerEscapes.mp4%';

UPDATE t_note
SET image_urls = REPLACE(
    image_urls,
    'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4',
    '/media/flower.mp4'
)
WHERE image_urls LIKE '%interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4%';
