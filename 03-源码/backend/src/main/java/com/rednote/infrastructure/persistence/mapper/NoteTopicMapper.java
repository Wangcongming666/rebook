package com.rednote.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rednote.infrastructure.persistence.po.NoteTopicPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoteTopicMapper extends BaseMapper<NoteTopicPO> {}
