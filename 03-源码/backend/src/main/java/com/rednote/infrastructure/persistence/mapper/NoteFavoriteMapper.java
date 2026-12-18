package com.rednote.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rednote.infrastructure.persistence.po.NoteFavoritePO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoteFavoriteMapper extends BaseMapper<NoteFavoritePO> {}
