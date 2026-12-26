package com.mindcare.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.dto.AppointmentAuditDTO;
import com.mindcare.dto.AppointmentBookDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ReviewSaveDTO;
import com.mindcare.dto.ScheduleQueryDTO;
import com.mindcare.dto.ScheduleSaveDTO;
import com.mindcare.vo.AppointmentVO;
import com.mindcare.vo.CounselorVO;
import com.mindcare.vo.ReviewVO;
import com.mindcare.vo.ScheduleVO;

import java.util.List;

public interface AppointmentService {
    /** 已认证且启用接单的咨询师列表（学生无需知道 ID 也能找到老师） */
    List<CounselorVO> listCounselors();

    List<ScheduleVO> listSchedules(ScheduleQueryDTO query);

    /** 学生为已完成的预约打分评价 */
    void saveReview(ReviewSaveDTO dto);

    /** 咨询师公开评价列表，供其他学生参考 */
    List<ReviewVO> reviews(Long counselorId);

    void saveSchedule(ScheduleSaveDTO dto);

    void deleteSchedule(Long id);

    Long book(AppointmentBookDTO dto);

    IPage<AppointmentVO> pageAppointments(PageQuery query);

    void audit(AppointmentAuditDTO dto);

    AppointmentVO detail(Long id);
}
