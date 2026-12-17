package com.noframe.tag.controller;

import com.noframe.common.result.Result;
import com.noframe.tag.service.TagService;
import com.noframe.tag.vo.TagVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 标签公开接口。
 */
@RestController
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
@Tag(name = "标签")
public class TagController {

    private final TagService tagService;

    @GetMapping
    @Operation(summary = "获取全部标签")
    public Result<List<TagVO>> list() {
        return Result.ok(tagService.listAll());
    }
}
