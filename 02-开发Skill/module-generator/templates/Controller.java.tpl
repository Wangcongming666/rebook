package com.rednote.controller;

import com.rednote.application.${module}.${Module}AppService;
import com.rednote.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/${path}")
@RequiredArgsConstructor
public class ${Module}Controller {

    private final ${Module}AppService appService;

    @GetMapping("/{id}")
    public Result<Object> getById(@PathVariable Long id) {
        return Result.ok(appService.getById(id));
    }
}
