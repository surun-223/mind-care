package com.mindcare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mindcare.entity.AssessmentReport;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface AssessmentReportMapper extends BaseMapper<AssessmentReport> {

    @Select("SELECT level, COUNT(*) AS cnt FROM assessment_report "
            + "WHERE deleted = 0 AND create_time BETWEEN #{start} AND #{end} GROUP BY level")
    List<Map<String, Object>> countByLevel(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("SELECT scale_id AS scaleId, COUNT(*) AS cnt, AVG(total_score) AS avgScore "
            + "FROM assessment_report WHERE deleted = 0 AND create_time BETWEEN #{start} AND #{end} "
            + "GROUP BY scale_id")
    List<Map<String, Object>> summaryByScale(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
