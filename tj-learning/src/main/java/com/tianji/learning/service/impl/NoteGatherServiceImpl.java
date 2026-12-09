package com.tianji.learning.service.impl;

import com.tianji.learning.domain.po.NoteGather;
import com.tianji.learning.mapper.NoteGatherMapper;
import com.tianji.learning.service.INoteGatherService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 笔记采集记录表 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-11-03
 */
@Service
public class NoteGatherServiceImpl extends ServiceImpl<NoteGatherMapper, NoteGather> implements INoteGatherService {

    @Override
    public Boolean isCollectedByCurrentUser(Long userId, Long noteId) {
        Integer count = lambdaQuery()
                .eq(NoteGather::getUserId, userId)
                .eq(NoteGather::getNoteId, noteId).count();
        return count > 0;
    }

    @Override
    public void deleteNoteGather(Long id, Long userId) {
        NoteGather one = lambdaQuery().eq(NoteGather::getUserId, userId)
                .eq(NoteGather::getNoteId, id).one();
        if (one != null) {
            removeById(one.getId());
        }
    }
}
