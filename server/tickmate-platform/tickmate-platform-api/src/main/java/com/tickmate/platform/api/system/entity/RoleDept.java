package com.tickmate.platform.api.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 角色与部门关联实体，对应数据库表 sys_role_dept，用于记录角色自定义数据范围时勾选的部门
 *
 * @author hguanchao
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_role_dept")
public class RoleDept implements Serializable {

    /**
     * 角色id
     */
    private Long roleId;

    /**
     * 部门id
     */
    private Long deptId;
}
