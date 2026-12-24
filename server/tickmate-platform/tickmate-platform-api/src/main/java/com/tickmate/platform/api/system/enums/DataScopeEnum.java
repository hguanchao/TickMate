package com.tickmate.platform.api.system.enums;

import com.tickmate.common.core.utils.ObjUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 角色数据范围
 *
 * @author hguanchao
 */
@Getter
@AllArgsConstructor
public enum DataScopeEnum {
    /**
     * 全部数据，不限制查看范围
     */
    ALL(1, "全部数据"),
    /**
     * 自定义数据，按角色勾选的部门范围查看
     */
    CUSTOM(2, "自定义数据"),
    /**
     * 本部门数据
     */
    DEPT(3, "本部门数据"),
    /**
     * 本部门及所有下级部门的数据
     */
    DEPT_AND_CHILD(4, "本部门及以下数据"),
    /**
     * 仅本人数据
     */
    SELF(5, "仅本人数据");

    /**
     * 数据范围取值
     */
    private final Integer code;

    /**
     * 数据范围描述
     */
    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 数据范围取值
     * @return 对应枚举，取值未定义时返回 null
     */
    public static DataScopeEnum of(Integer code) {
        return Arrays.stream(values())
                .filter(item -> ObjUtil.equals(item.getCode(), code))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断取值是否已定义
     *
     * @param code 数据范围取值
     * @return 是否已定义
     */
    public static boolean contains(Integer code) {
        return Arrays.stream(values()).anyMatch(item -> ObjUtil.equals(item.getCode(), code));
    }
}
