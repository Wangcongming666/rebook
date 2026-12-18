package com.rednote.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rednote.infrastructure.persistence.po.FavoriteFolderPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FavoriteFolderMapper extends BaseMapper<FavoriteFolderPO> {}
