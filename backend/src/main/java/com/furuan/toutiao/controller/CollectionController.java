package com.furuan.toutiao.controller;

import com.furuan.toutiao.common.Result;
import com.furuan.toutiao.dto.CollectionToggleRequest;
import com.furuan.toutiao.service.CollectionService;
import com.furuan.toutiao.vo.FavoriteToggleVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/collection")
@RequiredArgsConstructor
public class CollectionController {

    private final CollectionService collectionService;

    /**
     * 收藏/取消收藏切换：幂等，重复调用只切换状态不产生重复记录
     */
    @PostMapping("/toggle")
    public Result<FavoriteToggleVO> toggle(@RequestHeader(value = "Authorization", required = false) String authorization,
                                           @Valid @RequestBody CollectionToggleRequest request) {
        FavoriteToggleVO vo = collectionService.toggle(request, authorization);
        return Result.ok(vo.isFavorited() ? "收藏成功" : "已取消收藏", vo);
    }
}
