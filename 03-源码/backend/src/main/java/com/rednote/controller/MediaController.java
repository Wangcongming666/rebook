package com.rednote.controller;

import com.rednote.application.note.MediaAppService;
import com.rednote.application.note.MediaAppService.UploadVO;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaController {

    private final MediaAppService mediaAppService;

    @PostMapping("/upload")
    public Result<UploadVO> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(mediaAppService.uploadImage(SecurityContextHolderUtil.currentUserId(), file));
    }
}
