package com.tickmate.platform.api.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 启停状态，取值与 sys_user.status、sys_role.status 等字段一致
 *
 * @author hguanchao
 */
@Getter
@AllArgsConstructor
public enum EnableStatusEnum {

    /**
     * 禁用
     */
    DISABLED(0, "禁用"),
    /**
     * 正常（启用）
     */
    ENABLED(1, "正常");

    /**
     * 状态取值
     */
    private final Integer code;

    /**
     * 状态描述
     */
    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举，取值未定义时返回 null
     */
    public static EnableStatusEnum of(Integer code) {
        return Arrays.stream(values())
                .filter(item -> Objects.equals(item.code, code))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断取值是否属于已定义状态
     *
     * @param code 状态取值
     * @return 是否已定义
     */
    public static boolean contains(Integer code) {
        return of(code) != null;
    }

    /**
     * 判断当前枚举是否为指定取值
     *
     * @param code 状态取值
     * @return 是否一致
     */
    public boolean is(Integer code) {
        return Objects.equals(this.code, code);
    }
}
