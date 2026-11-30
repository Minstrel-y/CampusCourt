package com.campuscourt.backend.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysUserMapper  extends BaseMapper<SysUser> {
    @Select("SELECT * FROM sys_user WHERE user_id = #{id} FOR UPDATE")
    SysUser lock(@Param("id") Long id);

    @Update("UPDATE sys_user SET role = #{role} WHERE user_id = #{id} AND role IN ('USER', 'INSPECTOR')")
    int setStaffRole(@Param("id") Long id, @Param("role") String role);

    @Update("UPDATE sys_user SET status = #{status} WHERE user_id = #{id} AND role <> 'ADMIN'")
    int setNonAdminStatus(@Param("id") Long id, @Param("status") String status);
}
