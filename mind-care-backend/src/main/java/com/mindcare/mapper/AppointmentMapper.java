package com.mindcare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mindcare.entity.Appointment;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface AppointmentMapper extends BaseMapper<Appointment> {

    @Select("SELECT status, COUNT(*) AS cnt FROM appointment "
            + "WHERE deleted = 0 AND create_time BETWEEN #{start} AND #{end} GROUP BY status")
    List<Map<String, Object>> countByStatus(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("SELECT counselor_id AS counselorId, COUNT(*) AS cnt FROM appointment "
            + "WHERE deleted = 0 AND status = 'COMPLETED' AND create_time BETWEEN #{start} AND #{end} "
            + "GROUP BY counselor_id ORDER BY cnt DESC LIMIT 10")
    List<Map<String, Object>> topCounselors(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
