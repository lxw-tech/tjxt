package com.tianji.learning.controller;


import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.learning.domain.dto.LearningPlanDTO;
import com.tianji.learning.domain.vo.LearningLessonVO;
import com.tianji.learning.domain.vo.LearningPlanPageVO;
import com.tianji.learning.service.ILearningLessonService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * <p>
 * 学生课表 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-10-19
 */
@RestController
@RequestMapping("/lessons")
@Api(tags = "我的课表相关接口")
public class LearningLessonController {

    @Autowired
    private ILearningLessonService iLearningLessonService;
    @GetMapping("/now")
    @ApiOperation("查询我正在学习的课程")
    public LearningLessonVO queryMyCurrentLesson() {
        return iLearningLessonService.queryMyCurrentLesson();
    }

    @GetMapping("/{courseId:\\d+}/count")
    public Integer countLearningLessonByCourse(@PathVariable("courseId") Long courseId){
        return iLearningLessonService.countLearningLessonCourse(courseId);
    }

    @GetMapping("/page")
    @ApiOperation("分页查询我的课表")
    public PageDTO<LearningLessonVO> queryMyLessons(PageQuery query) {
        return iLearningLessonService.queryMyLessons(query);
    }

    @GetMapping("/plans")
    @ApiOperation("查询我的学习计划")
    public LearningPlanPageVO queryMyPlans(PageQuery query) {
        return iLearningLessonService.queryMyPlans(query);
    }

    @DeleteMapping("/{courseId:\\d+}")
    public void deleteExpiredLesson(@PathVariable("courseId") Long courseId){
        iLearningLessonService.deleteExpiredLesson(courseId);
    }

    @GetMapping("/{courseId:\\d+}/valid")
    public Long isLessonValid(@PathVariable("courseId") Long courseId){
        return iLearningLessonService.isLessonValid(courseId);
    }

    @GetMapping("/{courseId:\\d+}")
    public LearningLessonVO queryLearningLessonById(@PathVariable("courseId") Long courseId){
        return iLearningLessonService.queryLearningLessonById(courseId);
    }

    @PutMapping("/{courseId:\\d+}/restart")
    @ApiOperation("重新学习课程")
    public void restartLesson(@PathVariable("courseId") Long courseId){
        iLearningLessonService.restartLesson(courseId);
    }

    @ApiOperation("创建学习计划")
    @PostMapping("/plans")
    public void createLearningPlans(@Valid @RequestBody LearningPlanDTO planDTO){
        iLearningLessonService.createLearningPlans(planDTO.getCourseId(),planDTO.getFreq());
    }

}