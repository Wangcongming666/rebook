package com.rednote.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rednote.infrastructure.persistence.po.DirectMessagePO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DirectMessageMapper extends BaseMapper<DirectMessagePO> {
}
