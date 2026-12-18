package com.rednote.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("t_creator_daily_stat")
public class CreatorDailyStatPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long creatorId;
    private LocalDate statDate;
    private Integer noteCount;
    private Integer viewCount;
    private Integer likeCount;
    private Integer favoriteCount;
    private Integer commentCount;
    private Integer newFollowerCount;
}
