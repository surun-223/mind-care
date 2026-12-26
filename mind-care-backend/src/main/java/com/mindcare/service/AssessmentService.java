package com.mindcare.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.dto.AnswerSubmitDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ScaleSaveDTO;
import com.mindcare.entity.AssessmentReport;
import com.mindcare.entity.AssessmentScale;
import com.mindcare.vo.AssessmentAnswerVO;
import com.mindcare.vo.AssessmentResultVO;
import com.mindcare.vo.ScaleVO;

import java.util.List;

public interface AssessmentService {
    List<AssessmentScale> listScales();

    ScaleVO getScale(Long scaleId);

    AssessmentResultVO submit(AnswerSubmitDTO dto);

    IPage<AssessmentReport> myReports(PageQuery query);

    AssessmentResultVO reportDetail(Long reportId);

    /** 逐题作答明细：学生仅本人，咨询师/管理员可查看全部 */
    List<AssessmentAnswerVO> answers(Long recordId);

    /** 老师/管理员新建或编辑量表（含题目），计分规则按因子自动生成 */
    void saveScale(ScaleSaveDTO dto);

    /** 启用 / 停用量表，同步清理缓存 */
    void setScaleStatus(Long id, Integer status);

    /** 导出测评报告为文本，返回 {filename, content} */
    java.util.Map<String, String> exportReport(Long reportId);
}
