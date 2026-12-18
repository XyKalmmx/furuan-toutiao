package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 用户管理分页返回
 */
@Data
@AllArgsConstructor
public class UserListVO {

    private List<UserAdminVO> list;

    private long total;

    private int page;

    private int pageSize;
}
