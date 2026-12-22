package com.jeang.glpojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 校园服务站交接员档案。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("handover_staff")
public class HandoverStaff {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String station;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
