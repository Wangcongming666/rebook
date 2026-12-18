package com.rednote.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_review_record")
public class ReviewRecordPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long noteId;
    private Long operatorId;
    private String action;
    private String fromStatus;
    private String toStatus;
    private String reason;
    private LocalDateTime createdAt;
}
