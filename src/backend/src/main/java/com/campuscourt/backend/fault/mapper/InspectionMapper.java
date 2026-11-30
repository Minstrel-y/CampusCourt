package com.campuscourt.backend.fault.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.fault.entity.InspectionRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface InspectionMapper extends BaseMapper<InspectionRecord> {
    @Select("SELECT * FROM inspection_record WHERE report_id = #{reportId} ORDER BY inspected_at DESC")
    List<InspectionRecord> byReport(@Param("reportId") Long reportId);
}
