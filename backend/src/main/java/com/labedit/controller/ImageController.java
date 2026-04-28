package com.labedit.controller;

import com.labedit.common.Result;
import com.labedit.entity.Image;
import com.labedit.service.ImageService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final ImageService imageService;

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam Long userId,
                                              @RequestParam("file") MultipartFile file,
                                              @RequestParam(required = false) String tagNames) {
        Image image = imageService.uploadAndAnalyze(userId, file, tagNames);
        Map<String, Object> result = new HashMap<>();
        result.put("id", image.getId());
        result.put("url", image.getUrl());
        result.put("aiResult", image.getAiAnalysisResult());
        return Result.success(result);
    }
}
