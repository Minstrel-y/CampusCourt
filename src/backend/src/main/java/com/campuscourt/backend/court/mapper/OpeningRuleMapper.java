package com.campuscourt.backend.court.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.court.entity.CourtOpeningRule;
import org.apache.ibatis.annotations.*;

@Mapper
public interface OpeningRuleMapper extends BaseMapper<CourtOpeningRule> {
    @Update("UPDATE court_opening_rule SET status = 'INACTIVE' WHERE rule_id = #{id} AND status = 'ACTIVE'")
    int deactivate(@Param("id") Long id);
}
