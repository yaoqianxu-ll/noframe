package com.noframe.friend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户好友关系（双向两条记录）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user_friend")
public class SysUserFriend extends BaseEntity {

    private Long userId;

    private Long friendId;

    /** 0 待接受，1 已接受，2 已拒绝 */
    private Integer status;

    private String remark;
}
