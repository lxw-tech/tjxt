package com.tianji.learning.mapper;

import com.tianji.learning.domain.po.PointsBoardSeason;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
public interface PointsBoardSeasonMapper extends BaseMapper<PointsBoardSeason> {

    @Select("select * from points_board_season")
    List<PointsBoardSeason> querySeasonList();
}
