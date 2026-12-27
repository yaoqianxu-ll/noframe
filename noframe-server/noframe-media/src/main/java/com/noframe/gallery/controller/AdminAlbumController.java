package com.noframe.gallery.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.Result;
import com.noframe.gallery.dto.AlbumRequest;
import com.noframe.gallery.dto.PhotoRequest;
import com.noframe.gallery.service.GalleryService;
import com.noframe.gallery.vo.AlbumDetailVO;
import com.noframe.gallery.vo.AlbumVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台相册管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/albums")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-相册管理")
public class AdminAlbumController {

    private final GalleryService galleryService;

    @GetMapping
    @Operation(summary = "相册列表（含隐藏）")
    public Result<List<AlbumVO>> list() {
        return Result.ok(galleryService.listAdminAlbums());
    }

    @GetMapping("/{id}")
    @Operation(summary = "相册详情（含隐藏相册，供照片管理）")
    public Result<AlbumDetailVO> detail(@PathVariable Long id) {
        return Result.ok(galleryService.adminAlbumDetail(id));
    }

    @PostMapping
    @Operation(summary = "新建相册")
    public Result<Long> create(@Valid @RequestBody AlbumRequest request) {
        return Result.ok(galleryService.createAlbum(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑相册")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AlbumRequest request) {
        galleryService.updateAlbum(id, request);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除相册")
    public Result<Void> delete(@PathVariable Long id) {
        galleryService.deleteAlbum(id);
        return Result.ok();
    }

    @PostMapping("/{id}/photos")
    @Operation(summary = "添加照片")
    public Result<Long> addPhoto(@PathVariable Long id, @Valid @RequestBody PhotoRequest request) {
        return Result.ok(galleryService.addPhoto(id, request));
    }

    @PutMapping("/{id}/photos/{photoId}")
    @Operation(summary = "编辑照片")
    public Result<Void> updatePhoto(@PathVariable Long id, @PathVariable Long photoId,
                                    @Valid @RequestBody PhotoRequest request) {
        galleryService.updatePhoto(id, photoId, request);
        return Result.ok();
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    @Operation(summary = "删除照片")
    public Result<Void> deletePhoto(@PathVariable Long id, @PathVariable Long photoId) {
        galleryService.deletePhoto(id, photoId);
        return Result.ok();
    }
}
