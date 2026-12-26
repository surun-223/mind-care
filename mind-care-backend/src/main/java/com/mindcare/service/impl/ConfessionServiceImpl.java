package com.mindcare.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mindcare.common.BusinessException;
import com.mindcare.common.ResultCode;
import com.mindcare.dto.ConfessionSaveDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ReplySaveDTO;
import com.mindcare.entity.Confession;
import com.mindcare.entity.ConfessionReply;
import com.mindcare.entity.SysUser;
import com.mindcare.mapper.ConfessionMapper;
import com.mindcare.mapper.ConfessionReplyMapper;
import com.mindcare.mapper.SysUserMapper;
import com.mindcare.security.SecurityUser;
import com.mindcare.service.ConfessionService;
import com.mindcare.vo.ConfessionVO;
import com.mindcare.vo.RiskConfessionVO;
import com.mindcare.vo.RiskNoticeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConfessionServiceImpl implements ConfessionService {

    /** 危机信号关键词：命中即标记高风险并进入老师预警列表 */
    private static final List<String> RISK_KEYWORDS = List.of(
            "不想活", "自杀", "想死", "轻生", "结束生命", "自残", "割腕",
            "跳楼", "上吊", "活不下去", "伤害自己", "了结自己", "没有意义活着");

    private final ConfessionMapper confessionMapper;
    private final ConfessionReplyMapper replyMapper;
    private final SysUserMapper userMapper;

    @Override
    public Long publish(ConfessionSaveDTO dto) {
        SecurityUser user = currentUser();
        String code = UUID.randomUUID().toString().replace("-", "");
        Confession confession = new Confession();
        confession.setAnonymousNo("ANON" + code.substring(0, 10).toUpperCase());
        confession.setAuthorId(user.getUserId());
        confession.setNickname("匿名树洞#" + code.substring(10, 14));
        confession.setContent(dto.getContent());
        confession.setMoodTags(dto.getMoodTags());
        confession.setStatus("PENDING");
        confession.setReplyCount(0);
        String hit = RISK_KEYWORDS.stream().filter(k -> dto.getContent().contains(k))
                .collect(Collectors.joining(","));
        confession.setRiskLevel(hit.isEmpty() ? "NONE" : "HIGH");
        confession.setRiskHit(hit.isEmpty() ? null : hit);
        confession.setRiskHandled(0);
        confessionMapper.insert(confession);
        return confession.getId();
    }

    @Override
    public IPage<ConfessionVO> list(PageQuery query) {
        SecurityUser user = currentUser();
        boolean manager = user.getRoles().contains("ADMIN") || user.getRoles().contains("COUNSELOR");
        IPage<Confession> page = confessionMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Confession>lambdaQuery()
                        .ne(!manager, Confession::getStatus, "HIDDEN")
                        .eq(query.getStatus() != null, Confession::getStatus, query.getStatus())
                        .like(query.getKeyword() != null, Confession::getContent, query.getKeyword())
                        .orderByDesc(Confession::getCreateTime));
        return page.convert(this::toVO);
    }

    @Override
    public ConfessionVO detail(Long id) {
        Confession confession = confessionMapper.selectById(id);
        if (confession == null) {
            throw new BusinessException(ResultCode.CONFESSION_NOT_FOUND);
        }
        return toVO(confession);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reply(ReplySaveDTO dto) {
        Confession confession = confessionMapper.selectById(dto.getConfessionId());
        if (confession == null) {
            throw new BusinessException(ResultCode.CONFESSION_NOT_FOUND);
        }
        SecurityUser user = currentUser();
        ConfessionReply reply = new ConfessionReply();
        reply.setConfessionId(confession.getId());
        reply.setCounselorId(user.getUserId());
        reply.setContent(dto.getContent());
        reply.setIsAnonymous(dto.getIsAnonymous() == null ? 1 : dto.getIsAnonymous());
        reply.setStatus(1);
        replyMapper.insert(reply);

        confessionMapper.update(Wrappers.<Confession>lambdaUpdate()
                .eq(Confession::getId, confession.getId())
                .set(Confession::getStatus, "REPLIED")
                .setSql("reply_count = reply_count + 1"));
    }

    @Override
    public void hide(Long id) {
        Confession update = new Confession();
        update.setId(id);
        update.setStatus("HIDDEN");
        confessionMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Confession confession = confessionMapper.selectById(id);
        if (confession == null) {
            throw new BusinessException(ResultCode.CONFESSION_NOT_FOUND);
        }
        SecurityUser user = currentUser();
        boolean admin = user.getRoles().contains("ADMIN");
        if (!admin && !confession.getAuthorId().equals(user.getUserId())) {
            throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE);
        }
        confessionMapper.deleteById(id);
        replyMapper.delete(Wrappers.<ConfessionReply>lambdaQuery()
                .eq(ConfessionReply::getConfessionId, id));
    }

    @Override
    public List<RiskConfessionVO> risks() {
        return confessionMapper.selectList(Wrappers.<Confession>lambdaQuery()
                        .eq(Confession::getRiskLevel, "HIGH")
                        .orderByDesc(Confession::getCreateTime))
                .stream().map(c -> {
                    SysUser student = userMapper.selectById(c.getAuthorId());
                    return new RiskConfessionVO(c.getId(), c.getAnonymousNo(), c.getContent(), c.getRiskHit(),
                            c.getRiskHandled(), c.getCreateTime(), c.getAuthorId(),
                            student == null ? null : student.getRealName(),
                            student == null ? null : student.getPhone());
                }).toList();
    }

    @Override
    public void handleRisk(Long id) {
        Confession update = new Confession();
        update.setId(id);
        update.setRiskHandled(1);
        confessionMapper.updateById(update);
    }

    @Override
    public List<RiskNoticeVO> myRisks() {
        SecurityUser user = currentUser();
        return confessionMapper.selectList(Wrappers.<Confession>lambdaQuery()
                        .eq(Confession::getAuthorId, user.getUserId())
                        .eq(Confession::getRiskLevel, "HIGH")
                        .orderByDesc(Confession::getCreateTime))
                .stream().map(c -> new RiskNoticeVO(c.getId(), c.getContent(), c.getRiskHit(),
                        c.getRiskHandled(), c.getCreateTime()))
                .toList();
    }

    private ConfessionVO toVO(Confession confession) {
        ConfessionVO vo = new ConfessionVO();
        vo.setId(confession.getId());
        vo.setAnonymousNo(confession.getAnonymousNo());
        vo.setNickname(confession.getNickname());
        vo.setContent(confession.getContent());
        vo.setMoodTags(confession.getMoodTags());
        vo.setStatus(confession.getStatus());
        vo.setReplyCount(confession.getReplyCount());
        vo.setCreateTime(confession.getCreateTime());
        SecurityUser viewer = currentUser();
        vo.setOwn(confession.getAuthorId().equals(viewer.getUserId()));
        vo.setRiskLevel(confession.getRiskLevel());
        // 关键：authorId 不写入 VO，任何角色接口都不会泄露真实学生身份
        List<ConfessionReply> replies = replyMapper.selectList(
                Wrappers.<ConfessionReply>lambdaQuery()
                        .eq(ConfessionReply::getConfessionId, confession.getId())
                        .eq(ConfessionReply::getStatus, 1)
                        .orderByAsc(ConfessionReply::getCreateTime));
        vo.setReplies(replies.stream().map(r -> {
            ConfessionVO.ReplyVO rv = new ConfessionVO.ReplyVO();
            rv.setId(r.getId());
            rv.setContent(r.getContent());
            rv.setIsAnonymous(r.getIsAnonymous());
            rv.setCreateTime(r.getCreateTime());
            if (r.getIsAnonymous() != null && r.getIsAnonymous() == 0) {
                SysUser counselor = userMapper.selectById(r.getCounselorId());
                rv.setCounselorName(counselor == null ? "心理咨询师"
                        : (counselor.getRealName() == null ? counselor.getUsername() : counselor.getRealName()));
            } else {
                rv.setCounselorName("心理咨询师");
            }
            return rv;
        }).toList());
        return vo;
    }

    private SecurityUser currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser user)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }
}
