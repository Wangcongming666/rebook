package com.rednote.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("t_note_topic")
public class NoteTopicPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long noteId;
    private Long topicId;
}
