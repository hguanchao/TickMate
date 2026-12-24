package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 通用授权关系请求，用于角色授权菜单/部门、用户授权角色等场景
 *
 * @param <S> 授权id的类型（被授予的资源id，如菜单id、部门id、角色id）
 * @param <T> 被授权id的类型（接收授权的对象id，如角色id、用户id）
 *
 * @author hguanchao
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoleAuthorize<S, T> {

    /**
     * 授权id列表，即要授予出去的资源id（如菜单id、部门id、角色id）
     */
    @Schema(description = "授权id")
    private List<S> authorizeIds;

    /**
     * 被授权id列表，即接收授权的对象id（如角色id、用户id）
     */
    @Schema(description = "被授权id")
    private List<T> authorizedIds;
}
