package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glpojo.entity.AdminOperationLog;
import com.jeang.glpojo.dto.AdminLogPageQueryDTO;
import com.jeang.glpojo.vo.AdminLogVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AdminOperationLogMapper extends BaseMapper<AdminOperationLog> {

    IPage<AdminLogVO> selectLogPage(Page<AdminLogVO> page, @Param("query") AdminLogPageQueryDTO query);
}
