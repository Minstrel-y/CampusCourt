
package com.campuscourt.backend.court.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.court.entity.Court;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CourtMapper extends BaseMapper<Court> {
}
