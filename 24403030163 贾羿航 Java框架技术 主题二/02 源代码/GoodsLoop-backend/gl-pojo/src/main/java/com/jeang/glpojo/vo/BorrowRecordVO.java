package com.jeang.glpojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "借用记录")
public class BorrowRecordVO implements Serializable {

    private Long id;

    private Long itemId;

    private String itemTitle;

    private String coverImage;

    private Long ownerId;

    private String ownerName;

    private Long borrowerId;

    private String borrowerName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime endTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime actualReturnTime;

    private String handoverCode;

    private String handoverLocation;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime;

    private Integer status;

    private String statusDesc;

    @Schema(description = "是否已逾期")
    private Boolean overdue;

    @Schema(description = "逾期天数")
    private Long overdueDays;

    private String remark;

    private String cancelReason;

    private Boolean canCancel;

    private Boolean canLend;

    private Boolean canRequestReturn;

    private Boolean canReturn;

    private Boolean canReportAbnormal;
}
