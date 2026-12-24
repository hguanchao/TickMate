package com.tickmate.platform.api.system.enums;

import com.tickmate.common.core.constant.IntConst;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 菜单类型枚举，取值与 sys_menu.type 字段一致：0=目录 1=菜单 2=按钮
 *
 * @author hguanchao
 */
@Getter
@AllArgsConstructor
public enum MenuTypeEnum {
    /**
     * 目录
     */
    DIR(IntConst.ZERO, "目录"),
    /**
     * 菜单
     */
    MENU(IntConst.ONE, "菜单"),
    /**
     * 按钮
     */
    BUTTON(IntConst.TWO, "按钮");

    /**
     * 类型
     */
    private final Integer type;

    /**
     * 描述
     */
    private final String desc;

    /**
     * 判断类型取值是否为已定义的菜单类型
     *
     * @param type 菜单类型取值：0=目录 1=菜单 2=按钮
     * @return 是否已定义
     */
    public static boolean contains(Integer type) {
        for (MenuTypeEnum item : values()) {
            if (item.type.equals(type)) {
                return true;
            }
        }
        return false;
    }
}
