package com.noframe.friend.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.Result;
import com.noframe.friend.dto.FriendRequestCreate;
import com.noframe.friend.service.FriendService;
import com.noframe.friend.vo.FriendRequestVO;
import com.noframe.friend.vo.FriendVO;
import com.noframe.friend.vo.UserSearchVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 好友接口。
 */
@RestController
@RequestMapping("/api/v1/friends")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "好友")
public class FriendController {

    private final FriendService friendService;

    @GetMapping
    @Operation(summary = "好友列表")
    public Result<List<FriendVO>> list() {
        return Result.ok(friendService.listFriends(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/requests")
    @Operation(summary = "收到 / 发出的好友请求")
    public Result<List<FriendRequestVO>> requests() {
        return Result.ok(friendService.listRequests(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/search")
    @Operation(summary = "搜索用户")
    public Result<List<UserSearchVO>> search(@RequestParam @NotBlank(message = "关键词不能为空") String keyword) {
        return Result.ok(friendService.search(keyword, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/requests")
    @Operation(summary = "发起好友请求")
    public Result<FriendRequestVO> sendRequest(@Valid @RequestBody FriendRequestCreate request) {
        return Result.ok(friendService.sendRequest(request.getKeyword(), StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/requests/{id}/accept")
    @Operation(summary = "接受好友请求")
    public Result<Void> accept(@PathVariable Long id) {
        friendService.accept(id, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @PostMapping("/requests/{id}/reject")
    @Operation(summary = "拒绝好友请求")
    public Result<Void> reject(@PathVariable Long id) {
        friendService.reject(id, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "删除好友")
    public Result<Void> delete(@PathVariable Long userId) {
        friendService.deleteFriend(StpUtil.getLoginIdAsLong(), userId);
        return Result.ok();
    }
}
