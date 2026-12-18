package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 新闻评论分页返回，只统计一级评论数量
 */
@Data
@AllArgsConstructor
public class CommentListVO {

    private List<CommentVO> list;

    /** 一级评论总数 */
    private long total;

    private int page;

    private int pageSize;
}
