package com.campuscourt.backend.application.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.application.entity.SpecialApplicationItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface SpecialApplicationItemMapper extends BaseMapper<SpecialApplicationItem> {
    @Select("SELECT * FROM special_application_item WHERE application_id = #{id} ORDER BY court_id, booking_date, slot_id")
    List<SpecialApplicationItem> byApplication(@Param("id") Long id);
}
