package com.rednote.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rednote.infrastructure.persistence.po.NoteLikePO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoteLikeMapper extends BaseMapper<NoteLikePO> {}
