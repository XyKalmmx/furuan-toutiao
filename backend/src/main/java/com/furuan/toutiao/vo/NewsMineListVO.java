package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * “我的投稿”分页返回
 */
@Data
@AllArgsConstructor
public class NewsMineListVO {

    private List<NewsMineVO> list;

    private long total;

    private int page;

    private int size;
}
