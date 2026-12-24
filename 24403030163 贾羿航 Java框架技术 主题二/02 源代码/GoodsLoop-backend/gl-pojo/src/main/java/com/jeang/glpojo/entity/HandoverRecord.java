package com.jeang.glpojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 交接时的人员、地点与检查结果快照。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("handover_record")
public class HandoverRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long borrowId;
    private Long staffId;
    private String staffName;
    private String station;
    private String itemTitle;
    private String action;
    private String conditionNote;
    private LocalDateTime createTime;
}
