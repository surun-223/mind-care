package com.mindcare.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.dto.ConfessionSaveDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ReplySaveDTO;
import com.mindcare.vo.ConfessionVO;
import com.mindcare.vo.RiskConfessionVO;
import com.mindcare.vo.RiskNoticeVO;

import java.util.List;

public interface ConfessionService {
    Long publish(ConfessionSaveDTO dto);

    IPage<ConfessionVO> list(PageQuery query);

    ConfessionVO detail(Long id);

    void reply(ReplySaveDTO dto);

    void hide(Long id);

    /** 作者本人删除自己的匿名倾诉（管理员也可删除违规内容） */
    void delete(Long id);

    /** 风险预警列表：仅咨询师/管理员，含可回溯的真实身份 */
    List<RiskConfessionVO> risks();

    /** 标记风险倾诉已由老师介入处理 */
    void handleRisk(Long id);

    /** 当前用户自己发布的风险倾诉，用于登录后关怀提醒 */
    List<RiskNoticeVO> myRisks();
}
