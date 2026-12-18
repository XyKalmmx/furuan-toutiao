package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 新闻列表分页返回
 */
@Data
@AllArgsConstructor
public class NewsListVO {

    private List<NewsListItemVO> list;

    private long total;

    private long page;

    private long size;
}
