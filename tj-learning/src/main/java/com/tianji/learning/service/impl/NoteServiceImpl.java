package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tianji.api.client.remark.RemarkClient;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.constants.RemarkConstants;
import com.tianji.api.dto.remark.LikeRecordFormDTO;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.exceptions.ForbiddenException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.dto.NoteDTO;
import com.tianji.learning.domain.po.Note;
import com.tianji.learning.domain.po.NoteGather;
import com.tianji.learning.domain.query.NotePageQuery;
import com.tianji.learning.domain.vo.NotePageVo;
import com.tianji.learning.mapper.NoteGatherMapper;
import com.tianji.learning.mapper.NoteMapper;
import com.tianji.learning.service.INoteGatherService;
import com.tianji.learning.service.INoteService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户端笔记表 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-11-03
 */
@Service
@RequiredArgsConstructor
public class NoteServiceImpl extends ServiceImpl<NoteMapper, Note> implements INoteService {

    private final UserClient userClient;

    private final INoteGatherService  noteGatherService;

    private final RemarkClient  remarkClient;

    private final NoteGatherMapper noteGatherMapper;
    @Override
    public void addNotes(NoteDTO dto) {
        Long userId = UserContext.getUser();
        //校验课程id,小节id,章节id是否存在
        if(dto.getCourseId() == null || dto.getSectionId() == null || dto.getChapterId() == null){
            throw new BadRequestException("参数错误");
        }
        Note note = BeanUtils.copyProperties(dto, Note.class);
        note.setAuthorId(userId);
        save(note);
    }

    @Override
    public PageDTO<NotePageVo> queryPageNote(NotePageQuery pageQuery) {
        Long userId = UserContext.getUser();
        Boolean admin = pageQuery.getAdmin();
        if(admin){
            // 管理端：分页查询所有笔记（含隐藏、私有）
            Page<Note> page = lambdaQuery()
                    .page(pageQuery.toMpPageDefaultSortByCreateTimeDesc());
            List<Note> records = page.getRecords();
            if (CollectionUtils.isEmpty(records)) {
                return PageDTO.empty(page);
            }
            // 查询作者信息
            Set<Long> userIds = records.stream().map(Note::getAuthorId).collect(Collectors.toSet());
            List<UserDTO> userDTOS = userClient.queryUserByIds(userIds);
            Map<Long, UserDTO> userMap = userDTOS.stream().collect(Collectors.toMap(UserDTO::getId, dto -> dto));
            // 查询点赞集合
            List<Long> noteIds = records.stream().map(Note::getId).collect(Collectors.toList());
            Set<Long> bizLiked = remarkClient.isBizLiked(RemarkConstants.BIZ_TYPE_NOTE, noteIds);
            List<NotePageVo> list = new ArrayList<>(records.size());
            for (Note record : records) {
                NotePageVo vo = BeanUtils.copyProperties(record, NotePageVo.class);
                UserDTO author = userMap.get(record.getAuthorId());
                vo.setAuthorName(author == null ? null : author.getUsername());
                vo.setAuthorIcon(author == null ? null : author.getIcon());
                vo.setLiked(bizLiked.contains(record.getId()));
                list.add(vo);
            }
            return PageDTO.of(page, list);
        }else{
            //用户端笔记分页查询
            Page<Note> page = lambdaQuery()
                    .eq(Note::getCourseId, pageQuery.getCourseId())
                    .eq(Note::getSectionId, pageQuery.getSectionId())
                    .eq(pageQuery.getOnlyMine(), Note::getAuthorId, userId)
                    .eq(Note::getHidden, false)
                    .and(w -> w.eq(Note::getIsPrivate,false)
                                .or().eq(Note::getAuthorId, userId))
                    .page(pageQuery.toMpPageDefaultSortByCreateTimeDesc());
            //PO转VO
            List<Note> records = page.getRecords();
            if(CollectionUtils.isEmpty(records)){
                return PageDTO.empty(page);
            }
            //提取笔记作者id
            Set<Long> userIds = records.stream().map(Note::getAuthorId).collect(Collectors.toSet());
            //批量查询用户信息
            List<UserDTO> userDTOS = userClient.queryUserByIds(userIds);
            Map<Long, UserDTO> userMap = userDTOS.stream().collect(Collectors.toMap(UserDTO::getId, dto -> dto));
            //收集笔记id集合
            List<Long> noteIds = records.stream().map(Note::getId).collect(Collectors.toList());
            //查询点赞集合
            Set<Long> bizLiked = remarkClient.isBizLiked(RemarkConstants.BIZ_TYPE_NOTE, noteIds);
            List<NotePageVo> list = new ArrayList<>(records.size());
            for (Note record : records) {
                NotePageVo vo = BeanUtils.copyProperties(record, NotePageVo.class);
                vo.setAuthorName(userMap.get(record.getAuthorId()).getUsername());
                vo.setAuthorIcon(userMap.get(record.getAuthorId()).getIcon());
                //判断当前用户是否采集该笔记
                vo.setIsGathered(noteGatherService.isCollectedByCurrentUser(userId,record.getId()));
                vo.setLiked(bizLiked.contains(record.getId()));
                list.add(vo);
            }
            return PageDTO.of(page, list);
        }
    }

    @Override
    public void collectNote(Long id) {
        Long userId = UserContext.getUser();
        Note note = getById(id);
        if(note == null){
            throw new BadRequestException("笔记不存在");
        }
        if(Boolean.TRUE.equals(note.getHidden())){
            throw new BadRequestException("笔记被隐藏，无法被查看");
        }
        if(noteGatherService.isCollectedByCurrentUser(userId,id)){
            return;
        }
        NoteGather gather = new NoteGather();
        gather.setUserId(userId);
        gather.setNoteId(id);
        int i = noteGatherMapper.insert(gather);
        if(i > 0) {
            lambdaUpdate()
                     .eq(Note::getId, id)
                     .setSql("used_times = used_times + 1")
                     .update();
        }
    }

    @Override
    public void updateNote(Long id, NoteDTO dto) {
        Note note = getById(id);
        if(note == null){
            throw new BadRequestException("笔记不存在");
        }
        if(!Objects.equals(note.getAuthorId(), UserContext.getUser())){
            throw new ForbiddenException("无权修改他人笔记");
        }

        Note update = new Note();
        update.setId(id);
        update.setContent(dto.getContent());
        update.setIsPrivate(note.getIsPrivate());
        updateById(update);
    }

    @Override
    public void deleteNote(Long id) {
        Long userId = UserContext.getUser();
        Note note = getById(id);
        if(note == null){
            throw new BadRequestException("笔记不存在");
        }
        if(!Objects.equals(note.getAuthorId(), userId)){
            throw new ForbiddenException("无权删除他人笔记");
        }
        removeById(id);
    }

    @Override
    public void likeNote(Long id,Boolean liked) {
        Note note = getById(id);
        if(note == null){
            throw new BadRequestException("笔记不存在");
        }
        //remarkClient.
        LikeRecordFormDTO dto = new LikeRecordFormDTO();
        dto.setBizId(id);
        dto.setLiked(liked);
        dto.setBizType(RemarkConstants.BIZ_TYPE_NOTE);
        remarkClient.addLikeRecord(dto);
    }

    @Override
    public void unNotesGathers(Long id) {
        Long userId = UserContext.getUser();
        //更新笔记被采集的次数
        Note note = getById(id);
        if(note == null){
            throw new BadRequestException("笔记不存在");
        }
        //查询采集记录是否存在
        NoteGather one = noteGatherService.lambdaQuery()
                .eq(NoteGather::getUserId, userId)
                .eq(NoteGather::getNoteId, id).one();
        if(one == null ){
            return;
        }
        lambdaUpdate()
                .eq(Note::getId, id)
                .setSql(true,"used_times = GREATEST(used_times - 1, 0)")
                .update();
        //删除note_gather记录
        noteGatherService.deleteNoteGather(id,userId);
    }
}