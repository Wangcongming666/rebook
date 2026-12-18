package com.rednote.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_topic")
public class TopicPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String description;
    private Integer noteCount;
    private Double hotScore;
    private LocalDateTime createdAt;
}
