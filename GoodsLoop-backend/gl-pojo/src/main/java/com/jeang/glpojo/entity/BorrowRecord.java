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
 * 借用记录（预约、借出、归还共用一条记录）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("borrow_record")
public class BorrowRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long itemId;

    private Long ownerId;

    private Long borrowerId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private LocalDateTime actualReturnTime;

    private String handoverCode;

    private String handoverLocation;

    /**
     * 状态：0-待借出，1-借用中，2-已归还，3-已取消，4-已驳回，5-待确认归还
     */
    private Integer status;

    private String remark;

    private String cancelReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
