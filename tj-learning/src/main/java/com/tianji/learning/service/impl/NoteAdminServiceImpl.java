package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.api.cache.CategoryCache;
import com.tianji.api.client.course.CourseClient;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.dto.course.CatalogueDTO;
import com.tianji.api.dto.course.CourseFullInfoDTO;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.learning.domain.po.Note;
import com.tianji.learning.domain.po.NoteGather;
import com.tianji.learning.domain.query.NoteAdminPageQuery;
import com.tianji.learning.domain.vo.NoteAdminVO;
import com.tianji.learning.mapper.NoteMapper;
import com.tianji.learning.service.INoteAdminService;
import com.tianji.learning.service.INoteGatherService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoteAdminServiceImpl extends ServiceImpl<NoteMapper, Note> implements INoteAdminService {

    private final CourseClient  courseClient;

    private final UserClient userClient;

    private final CategoryCache categoryCache;

    private final INoteGatherService  noteGatherService;
    @Override
    public PageDTO<NoteAdminVO> pageQuery(NoteAdminPageQuery query) {
        //根据课程名称搜索关键词查询课程id
        String name = query.getName();
        List<Long> cIds = null;
        if(StringUtils.isNotEmpty(name)){
            cIds = courseClient.queryCidByName(name);
            if(CollectionUtils.isEmpty(cIds)){
                return PageDTO.empty(0L,0L);
            }
        }
        Page<Note> page = lambdaQuery()
                .eq(query.getHidden() != null,Note::getHidden, query.getHidden())
                .in(CollectionUtils.isNotEmpty(cIds),Note::getCourseId, cIds)
                .gt(query.getBeginTime() != null,Note::getCreateTime, query.getBeginTime())
                .le(query.getEndTime() != null,Note::getCreateTime, query.getEndTime())
                .page(query.toMpPageDefaultSortByCreateTimeDesc());

        List<Note> records = page.getRecords();
        if(CollectionUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }

        //查询课程全部信息
        Map<Long,CourseFullInfoDTO> map = new HashMap<Long,CourseFullInfoDTO>();
        for (Note record : records) {
            CourseFullInfoDTO courseInfo = courseClient
                    .getCourseInfoById(record.getCourseId(), true, false);
            map.put(record.getId(), courseInfo);
        }

        //查询笔记作者信息
        Set<UserDTO> set = new HashSet<>();
        for (Note record : records) {
            UserDTO userDTO = userClient.queryUserById(record.getAuthorId());
            set.add(userDTO);
        }
        Map<Long, UserDTO> userMap = set.stream().collect(Collectors.toMap(UserDTO::getId, userDTO -> userDTO));

        //查询采集人信息
        Map<Long,Set<String>> gatherMap = new HashMap<>();
        for (Note record : records) {
            List<NoteGather> list = noteGatherService.lambdaQuery().eq(NoteGather::getNoteId, record.getId()).list();
            if(list == null || list.isEmpty()){
                continue;
            }
            List<Long> uIds = list.stream().map(NoteGather::getUserId).collect(Collectors.toList());
            List<UserDTO> userDTOS = userClient.queryUserByIds(uIds);
            Set<String> nameSet = userDTOS.stream().map(UserDTO::getName).collect(Collectors.toSet());
            gatherMap.put(record.getId(), nameSet);
        }

        List<NoteAdminVO> voList = new ArrayList<>();
        //PO转VO
        for (Note record : records) {
            NoteAdminVO noteAdminVO = BeanUtils.copyProperties(record, NoteAdminVO.class);
            CourseFullInfoDTO cInfo = map.get(record.getId());
            List<CatalogueDTO> chapters = cInfo.getChapters();
            Map<Long, CatalogueDTO> chapterMap = chapters.stream()
                    .collect(Collectors.toMap(CatalogueDTO::getId, catalogueDTO -> catalogueDTO));
            CatalogueDTO dto = chapterMap.get(record.getChapterId());
            List<CatalogueDTO> sections = dto.getSections();
            Map<Long, CatalogueDTO> sectionMap = sections.stream().collect(Collectors.toMap(CatalogueDTO::getId, section -> section));
            noteAdminVO.setCourseName(cInfo.getName());
            noteAdminVO.setChapterName(dto.getName());
            noteAdminVO.setSectionName(sectionMap.get(record.getSectionId()).getName());
            noteAdminVO.setAuthorName(userMap.get(record.getAuthorId()).getName());
            noteAdminVO.setAuthorPhone(userMap.get(record.getAuthorId()).getCellPhone());
            noteAdminVO.setAnswerAmount(record.getLikedTimes());
            //拿到三级分类id列表
            noteAdminVO.setCategoryNames(categoryCache.getNameByLv3Id(cInfo.getThirdCateId()));
            Set<String> names = gatherMap.get(record.getId());
            if(CollectionUtils.isNotEmpty(names)){
                noteAdminVO.setGathers(new ArrayList<>(names));
            }
            voList.add(noteAdminVO);
        }

        return PageDTO.of(page, voList);
    }

    @Override
    public NoteAdminVO queryById(Long id) {
        Note note = getById(id);
        if(note == null){
            throw new BadRequestException("笔记不存在");
        }
        NoteAdminVO vo = BeanUtils.copyProperties(note, NoteAdminVO.class);

        CourseFullInfoDTO courseInfo = courseClient.getCourseInfoById(note.getCourseId(), true, false);
        vo.setCourseName(courseInfo.getName());
        List<CatalogueDTO> chapters = courseInfo.getChapters();
        Map<Long, CatalogueDTO> map = chapters.stream()
                         .collect(Collectors
                         .toMap(CatalogueDTO::getId, catalogueDTO -> catalogueDTO));
        vo.setChapterName(map.get(note.getChapterId()).getName());
        Map<Long, CatalogueDTO> chapterMap = chapters.stream()
                .collect(Collectors.toMap(CatalogueDTO::getId, catalogueDTO -> catalogueDTO));
        CatalogueDTO dto = chapterMap.get(note.getChapterId());
        List<CatalogueDTO> sections = dto.getSections();
        Map<Long, CatalogueDTO> sectionMap = sections.stream().collect(Collectors.toMap(CatalogueDTO::getId, section -> section));
        vo.setSectionName(sectionMap.get(note.getSectionId()).getName());
        UserDTO userDTO = userClient.queryUserById(note.getAuthorId());
        vo.setAuthorName(userDTO.getName());
        vo.setAuthorPhone(userDTO.getCellPhone());
        vo.setAnswerAmount(note.getLikedTimes());
        vo.setCategoryNames(categoryCache.getNameByLv3Id(courseInfo.getThirdCateId()));

        //查询采集人信息
        List<NoteGather> list = noteGatherService.lambdaQuery().eq(NoteGather::getNoteId, note.getId()).list();
        if(list != null){
            List<Long> uIds = list.stream().map(NoteGather::getUserId).collect(Collectors.toList());
            List<UserDTO> userDTOS = userClient.queryUserByIds(uIds);
            Set<String> nameSet = userDTOS.stream().map(UserDTO::getName).collect(Collectors.toSet());
            vo.setGathers(new ArrayList<>(nameSet));
        }
        return vo;
    }

    @Override
    public void hiddenOrShow(Long id, Boolean hidden) {
        Note note = getById(id);
        if(note == null){
            throw new BadRequestException("笔记不存在");
        }
        note.setHidden(hidden);
        updateById(note);
    }
}