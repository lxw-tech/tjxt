package com.tianji.learning.service;

import com.tianji.learning.domain.po.SignRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.learning.domain.vo.SignResultVO;

import java.util.List;

/**
 * <p>
 * 签到记录表 服务类
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
public interface ISignRecordService extends IService<SignRecord> {

    SignResultVO addSignRecords();

    /**
     * 查询当前用户的签到记录
     */
    List<SignRecord> queryMySignRecords();
}