package com.rednote.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_notification")
public class NotificationPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String eventId;
    private Long receiverId;
    private Long senderId;
    private String type;
    private Long targetId;
    private String content;
    private Integer isRead;
    private LocalDateTime createdAt;
}
