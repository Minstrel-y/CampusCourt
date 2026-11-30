package com.campuscourt.backend.court.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.court.entity.CourtSlotRestriction;
import org.apache.ibatis.annotations.*;

@Mapper
public interface RestrictionMapper extends BaseMapper<CourtSlotRestriction> {
    @Update("UPDATE court_slot_restriction SET status = 'RELEASED' WHERE restriction_id = #{id} AND status = 'ACTIVE' AND restriction_type <> 'MAINTENANCE'")
    int release(@Param("id") Long id);
}
