package com.tianji.learning.service;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.learning.domain.po.LearningLesson;
import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.learning.domain.vo.LearningLessonVO;

import java.util.List;

/**
 * <p>
 * 学生课表 服务类
 * </p>
 *
 * @author author
 * @since 2026-10-19
 */
public interface ILearningLessonService extends IService<LearningLesson> {

    void addUserLessons(Long userId, List<Long> courseIds);

    LearningLessonVO queryMyCurrentLesson();

    Integer countLearningLessonCourse(Long courseId);

    PageDTO<LearningLessonVO> queryMyLessons(PageQuery query);

    List<LearningLessonVO> queryMyPlans();

    void deleteUserLessons(Long userId, List<Long> courseIds);

    void deleteExpiredLesson(Long courseId);

    Long isLessonValid(Long courseId);

    LearningLessonVO queryLearningLessonById(Long courseId);


}
