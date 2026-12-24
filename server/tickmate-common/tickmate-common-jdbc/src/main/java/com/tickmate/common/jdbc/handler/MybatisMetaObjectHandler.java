package com.tickmate.common.jdbc.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.utils.DateUtil;
import com.tickmate.common.security.model.AuthUser;
import com.tickmate.common.security.utils.AuthUtil;
import org.apache.ibatis.reflection.MetaObject;

import java.util.Date;

/**
 * MyBatis自动填充功能
 *
 * @author hguanchao
 */
public class MybatisMetaObjectHandler implements MetaObjectHandler {

    /**
     * 插入时自动填充租户id、创建人/更新人、创建/更新时间与逻辑删除标记
     *
     * @param metaObject 实体元对象
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        AuthUser authUser = AuthUtil.getUser();
        if (authUser != null) {
            this.strictInsertFill(metaObject, "tenantId", String.class, authUser.getTenantId());
            this.strictInsertFill(metaObject, "createUser", Long.class, authUser.getId());
            this.strictInsertFill(metaObject, "updateUser", Long.class, authUser.getId());
        }
        this.strictInsertFill(metaObject, "createTime", Date.class, DateUtil.now());
        this.strictInsertFill(metaObject, "updateTime", Date.class, DateUtil.now());
        this.strictInsertFill(metaObject, "isDeleted", Integer.class, IntConst.ZERO);
    }

    /**
     * 更新时自动填充更新人与更新时间
     *
     * @param metaObject 实体元对象
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updateUser", Long.class, AuthUtil.getUserId());
        this.strictUpdateFill(metaObject, "updateTime", Date.class, DateUtil.now());
    }
}
