package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jeang.glpojo.entity.HandoverStaff;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HandoverStaffMapper extends BaseMapper<HandoverStaff> {
    @Select("SELECT id, name, station, status, create_time, update_time FROM handover_staff WHERE id = #{id} FOR UPDATE")
    HandoverStaff selectForUpdate(@Param("id") Long id);
}
