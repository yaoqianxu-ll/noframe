package com.noframe.gallery.controller;

import com.noframe.common.result.Result;
import com.noframe.gallery.service.GalleryService;
import com.noframe.gallery.vo.AlbumDetailVO;
import com.noframe.gallery.vo.AlbumVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台相册接口。
 */
@RestController
@RequestMapping("/api/v1/gallery")
@RequiredArgsConstructor
@Tag(name = "相册")
public class GalleryController {

    private final GalleryService galleryService;

    @GetMapping
    @Operation(summary = "相册列表（仅展示）")
    public Result<List<AlbumVO>> list() {
        return Result.ok(galleryService.listPublicAlbums());
    }

    @GetMapping("/{slug}")
    @Operation(summary = "相册详情（含照片）")
    public Result<AlbumDetailVO> detail(@PathVariable String slug) {
        return Result.ok(galleryService.albumDetail(slug));
    }
}
