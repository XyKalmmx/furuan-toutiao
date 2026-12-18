package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 我的评论分页返回
 */
@Data
@AllArgsConstructor
public class CommentMineListVO {

    private List<CommentMineVO> list;

    private long total;

    private int page;

    private int pageSize;
}
