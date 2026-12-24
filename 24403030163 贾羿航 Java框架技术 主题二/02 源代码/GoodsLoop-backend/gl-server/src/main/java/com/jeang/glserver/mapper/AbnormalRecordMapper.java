package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glpojo.dto.AbnormalPageQueryDTO;
import com.jeang.glpojo.entity.AbnormalRecord;
import com.jeang.glpojo.vo.AbnormalVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 异常记录数据访问层
 */
@Mapper
public interface AbnormalRecordMapper extends BaseMapper<AbnormalRecord> {

    /**
     * 异常记录分页多条件查询（动态 SQL，联表查询物品与上报人）
     */
    Page<AbnormalVO> selectAbnormalPage(Page<AbnormalVO> page, @Param("query") AbnormalPageQueryDTO query);
}
