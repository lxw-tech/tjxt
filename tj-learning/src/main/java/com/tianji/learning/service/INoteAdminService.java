package com.tianji.learning.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.po.Note;
import com.tianji.learning.domain.query.NoteAdminPageQuery;
import com.tianji.learning.domain.vo.NoteAdminVO;

public interface INoteAdminService  extends IService<Note> {

    PageDTO<NoteAdminVO> pageQuery(NoteAdminPageQuery query);

    NoteAdminVO queryById(Long id);

    void hiddenOrShow(Long id, Boolean hidden);
}
