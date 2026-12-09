package com.tianji.learning.service;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.dto.NoteDTO;
import com.tianji.learning.domain.po.Note;
import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.learning.domain.query.NotePageQuery;
import com.tianji.learning.domain.vo.NotePageVo;

import javax.validation.Valid;

/**
 * <p>
 * 用户端笔记表 服务类
 * </p>
 *
 * @author author
 * @since 2026-11-03
 */
public interface INoteService extends IService<Note> {

    void addNotes(@Valid NoteDTO dto);

    PageDTO<NotePageVo> queryPageNote(NotePageQuery pageQuery);

    void collectNote(Long id);

    void updateNote(Long id, @Valid NoteDTO dto);

    void deleteNote(Long id);

    void likeNote(Long id,Boolean liked);

    void unNotesGathers(Long id);
}
