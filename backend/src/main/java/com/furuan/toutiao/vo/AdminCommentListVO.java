package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 后台评论分页返回
 */
@Data
@AllArgsConstructor
public class AdminCommentListVO {

    private List<AdminCommentVO> list;

    private long total;

    private int page;

    private int pageSize;
}
