package com.jeang.glpojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 异常记录
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("abnormal_record")
public class AbnormalRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long borrowId;

    private Long itemId;

    private Long userId;

    /**
     * 责任方用户ID，由管理员处理时判定；为空表示未判定责任
     */
    private Long responsibleUserId;

    /**
     * 交接员ID，交接工作台登记异常时记录；普通异常登记为空
     */
    private Long staffId;

    /**
     * 1-损坏，2-丢失，3-逾期，4-其他
     */
    private Integer type;

    private String description;

    private String images;

    /**
     * 0-待处理，1-已处理
     */
    private Integer handleStatus;

    private String handleRemark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
