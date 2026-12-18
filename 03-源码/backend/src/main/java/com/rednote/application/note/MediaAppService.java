package com.rednote.application.note;

import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.port.InfrastructurePorts.MediaStoragePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaAppService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "video/mp4", "video/webm"
    );
    private static final long MAX_BYTES = 20L * 1024 * 1024;

    private final MediaStoragePort mediaStoragePort;

    public record UploadVO(String url, long size, String contentType) {}

    public UploadVO uploadImage(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "上传文件不能为空");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BizException(ErrorCode.BAD_REQUEST, "单个媒体文件大小不能超过 20MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅支持 JPG / PNG / WEBP / GIF 图片或 MP4 / WEBM 视频");
        }
        String ext = switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            case "video/mp4" -> ".mp4";
            case "video/webm" -> ".webm";
            default -> ".jpg";
        };
        String objectName = "notes/" + userId + "/" + UUID.randomUUID() + ext;
        try {
            String url = mediaStoragePort.upload(objectName, file.getInputStream(), file.getSize(), contentType);
            log.info("图片上传成功 userId={} objectName={}", userId, objectName);
            return new UploadVO(url, file.getSize(), contentType);
        } catch (IOException e) {
            log.error("读取上传图片流失败 userId={}", userId, e);
            throw new BizException(ErrorCode.INTERNAL_ERROR, "图片上传失败，请重试");
        }
    }
}
