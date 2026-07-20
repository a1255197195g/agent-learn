package com.example.ssechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ssechat.common.AppException;
import com.example.ssechat.common.ErrorCode;
import com.example.ssechat.domain.DocKnowledgeBaseMemberPO;
import com.example.ssechat.domain.DocKnowledgeBasePO;
import com.example.ssechat.dto.AddMemberRequest;
import com.example.ssechat.dto.CreateKnowledgeBaseRequest;
import com.example.ssechat.dto.KnowledgeBaseVO;
import com.example.ssechat.mapper.DocKnowledgeBaseMapper;
import com.example.ssechat.mapper.DocKnowledgeBaseMemberMapper;
import com.example.ssechat.mapper.SysRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class KnowledgeBaseService {

    private final DocKnowledgeBaseMapper kbMapper;
    private final DocKnowledgeBaseMemberMapper memberMapper;
    private final SysRoleMapper roleMapper;

    @Transactional
    public KnowledgeBaseVO create(CreateKnowledgeBaseRequest req, Long userId) {
        DocKnowledgeBasePO kb = new DocKnowledgeBasePO();
        kb.setName(req.getName());
        kb.setDescription(req.getDescription());
        kb.setCreatorId(userId);
        kbMapper.insert(kb);

        // 创建者自动成为KB_OWNER
        Long ownerRoleId = roleMapper.findIdByCode("KB_OWNER");
        if (ownerRoleId == null) throw new AppException(ErrorCode.INTERNAL_ERROR, "角色数据未初始化，请执行rag_init.sql");

        DocKnowledgeBaseMemberPO member = new DocKnowledgeBaseMemberPO();
        member.setKnowledgeBaseId(kb.getId());
        member.setUserId(userId);
        member.setRoleId(ownerRoleId);
        memberMapper.insert(member);

        return toVO(kb, "KB_OWNER");
    }

    public List<KnowledgeBaseVO> listMyKnowledgeBases(Long userId) {
        List<Long> kbIds = memberMapper.listKnowledgeBaseIdsByUserId(userId);
        if (kbIds.isEmpty()) return List.of();

        return kbIds.stream().map(kbId -> {
            DocKnowledgeBasePO kb = kbMapper.selectById(kbId);
            if (kb == null) return null;
            String roleCode = memberMapper.getRoleCode(kbId, userId);
            return toVO(kb, roleCode);
        }).filter(v -> v != null).collect(Collectors.toList());
    }

    public KnowledgeBaseVO getById(Long kbId, Long userId) {
        DocKnowledgeBasePO kb = kbMapper.selectById(kbId);
        if (kb == null) throw new AppException(ErrorCode.NOT_FOUND, "知识库不存在");
        requireMember(kbId, userId);
        String roleCode = memberMapper.getRoleCode(kbId, userId);
        return toVO(kb, roleCode);
    }

    @Transactional
    public void addMember(Long kbId, AddMemberRequest req, Long operatorId) {
        requireOwner(kbId, operatorId);
        Long roleId = roleMapper.findIdByCode(req.getRoleCode());
        if (roleId == null) throw new AppException(ErrorCode.BAD_REQUEST, "无效的角色编码");
        if (memberMapper.existsCount(kbId, req.getUserId()) > 0) {
            throw new AppException(ErrorCode.BAD_REQUEST, "该用户已是知识库成员");
        }
        DocKnowledgeBaseMemberPO member = new DocKnowledgeBaseMemberPO();
        member.setKnowledgeBaseId(kbId);
        member.setUserId(req.getUserId());
        member.setRoleId(roleId);
        memberMapper.insert(member);
    }

    @Transactional
    public void removeMember(Long kbId, Long targetUserId, Long operatorId) {
        requireOwner(kbId, operatorId);
        memberMapper.deleteMember(kbId, targetUserId);
    }

    public void requireMember(Long kbId, Long userId) {
        if (memberMapper.existsCount(kbId, userId) == 0) {
            throw new AppException(ErrorCode.FORBIDDEN, "无权访问该知识库");
        }
    }

    public void requireOwner(Long kbId, Long userId) {
        String code = memberMapper.getRoleCode(kbId, userId);
        if (!"KB_OWNER".equals(code)) {
            throw new AppException(ErrorCode.FORBIDDEN, "仅知识库所有者可执行此操作");
        }
    }

    private KnowledgeBaseVO toVO(DocKnowledgeBasePO kb, String roleCode) {
        return KnowledgeBaseVO.builder()
                .id(kb.getId())
                .name(kb.getName())
                .description(kb.getDescription())
                .creatorId(kb.getCreatorId())
                .roleCode(roleCode)
                .createTime(kb.getCreateTime())
                .updateTime(kb.getUpdateTime())
                .build();
    }
}
