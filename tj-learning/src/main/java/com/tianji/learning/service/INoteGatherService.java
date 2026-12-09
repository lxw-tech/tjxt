package com.tianji.learning.service;

import com.tianji.learning.domain.po.NoteGather;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 笔记采集记录表 服务类
 * </p>
 *
 * @author author
 * @since 2026-11-03
 */
public interface INoteGatherService extends IService<NoteGather> {

    Boolean isCollectedByCurrentUser(Long userId, Long noteId);

    void deleteNoteGather(Long id, Long userId);
}
