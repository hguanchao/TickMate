package com.tickmate.common.core.enums;

import com.tickmate.common.core.constant.IntConst;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 性别枚举：维护性别编码、中文描述与对应的默认头像
 *
 * @author hguanchao
 */
@Getter
@AllArgsConstructor
public enum GenderEnum {
    /**
     * 性别：男
     */
    MAN(IntConst.ONE, "男", "https://cdn4.iconfinder.com/data/icons/avatars-xmas-giveaway/128/man_male_avatar_portrait-128.png"),
    /**
     * 性别：女
     */
    GIRL(IntConst.TWO, "女", "https://cdn4.iconfinder.com/data/icons/avatars-xmas-giveaway/128/girl_avatar_child_kid-128.png"),
    ;

    /**
     * 性别
     */
    private final Integer gender;
    /**
     * 描述
     */
    private final String describe;
    /**
     * 默认头像
     */
    private final String avatar;

    /**
     * 根据性别获取默认头像
     *
     * @param gender 性别
     * @return 头像路径
     */
    public static String getAvatar(Integer gender) {
        for (GenderEnum en : values()) {
            if (en.gender.equals(gender)) {
                return en.avatar;
            }
        }
        return null;
    }
}
