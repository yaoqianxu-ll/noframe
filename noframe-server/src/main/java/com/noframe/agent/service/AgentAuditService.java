package com.noframe.agent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.agent.entity.AiAgentAudit;
import com.noframe.agent.mapper.AiAgentAuditMapper;
import com.noframe.agent.vo.AgentAuditDetailVO;
import com.noframe.agent.vo.AgentAuditVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Agent 写操作审计。
 *
 * <p>成功审计与业务落库处于同一事务：审计写不进去时整次变更回滚；失败审计使用独立事务，
 * 保证业务失败时也能留下记录。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentAuditService {

    private final AiAgentAuditMapper auditMapper;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.REQUIRED)
    public void recordSuccess(Long runId, Long userId, String action, String targetType,
                              Long targetId, Object before, Object after, String clientIp) {
        save(runId, userId, action, targetType, targetId, before, after, true, null, clientIp, false);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Long runId, Long userId, String action, String targetType,
                              Long targetId, Object before, Object after, String error, String clientIp) {
        save(runId, userId, action, targetType, targetId, before, after, false, error, clientIp, true);
    }

    public PageResult<AgentAuditVO> page(long page, long pageSize, Long userId, Integer success) {
        LambdaQueryWrapper<AiAgentAudit> wrapper = new LambdaQueryWrapper<AiAgentAudit>()
                .orderByDesc(AiAgentAudit::getId);
        if (userId != null) {
            wrapper.eq(AiAgentAudit::getUserId, userId);
        }
        if (success != null) {
            wrapper.eq(AiAgentAudit::getSuccess, success);
        }
        Page<AiAgentAudit> result = auditMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    public AgentAuditDetailVO detail(Long id) {
        AiAgentAudit audit = auditMapper.selectById(id);
        if (audit == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "审计记录不存在");
        }
        AgentAuditDetailVO vo = new AgentAuditDetailVO();
        copy(audit, vo);
        vo.setBeforeJson(audit.getBeforeJson());
        vo.setAfterJson(audit.getAfterJson());
        return vo;
    }

    private void save(Long runId, Long userId, String action, String targetType, Long targetId,
                      Object before, Object after, boolean success, String error, String clientIp,
                      boolean quiet) {
        try {
            AiAgentAudit audit = new AiAgentAudit();
            audit.setRunId(runId);
            audit.setUserId(userId);
            audit.setAction(action);
            audit.setTargetType(targetType);
            audit.setTargetId(targetId);
            audit.setBeforeJson(writeJson(before));
            audit.setAfterJson(writeJson(after));
            audit.setSuccess(success ? 1 : 0);
            audit.setError(truncate(error, 1000));
            audit.setClientIp(truncate(clientIp, 64));
            auditMapper.insert(audit);
        } catch (Exception e) {
            log.error("Agent audit write failed, runId={}, userId={}, success={}", runId, userId, success, e);
            if (!quiet) {
                throw new BusinessException("审计写入失败，本次变更已回滚");
            }
        }
    }

    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BusinessException("审计内容序列化失败");
        }
    }

    private AgentAuditVO toVO(AiAgentAudit audit) {
        AgentAuditVO vo = new AgentAuditVO();
        copy(audit, vo);
        return vo;
    }

    private void copy(AiAgentAudit audit, AgentAuditVO vo) {
        vo.setId(audit.getId());
        vo.setRunId(audit.getRunId());
        vo.setUserId(audit.getUserId());
        vo.setAction(audit.getAction());
        vo.setTargetType(audit.getTargetType());
        vo.setTargetId(audit.getTargetId());
        vo.setSuccess(audit.getSuccess());
        vo.setError(audit.getError());
        vo.setClientIp(audit.getClientIp());
        vo.setCreateTime(audit.getCreateTime());
    }

    private String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
