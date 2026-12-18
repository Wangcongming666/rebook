package com.rednote.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_report")
public class ReportPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long noteId;
    private Long reporterId;
    private String category;
    private String detail;
    private String status;
    private String handleResult;
    private LocalDateTime createdAt;
}
