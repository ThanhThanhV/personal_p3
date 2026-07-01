package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PricePolicyItemEffectiveDTO;
import com.xdp.condition.sdk.model.PricePolicyItemEffective;
import com.xdp.condition.sdk.repository.PricePolicyItemEffectiveRepo;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.SnowflakeId;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Tag(name = "PricePolicyItemEffective")
public class PricePolicyItemEffectiveService {

    private final PricePolicyItemEffectiveRepo repo;

    @Transactional(readOnly = true)
    public List<PricePolicyItemEffectiveDTO> list(RequestContext ctx, Long policyId) {
        return repo.findByCompanyIdAndPolicyIdAndStatus(ctx.getCompanyId(), policyId, 1)
                .stream()
                .map(PricePolicyItemEffectiveDTO::fromEntity)
                .toList();
    }

    @Transactional
    public PricePolicyItemEffectiveDTO save(RequestContext ctx, Long policyId,
                                            PricePolicyItemEffectiveDTO dto) {
        Instant now = ctx.getRequestTime();

        PricePolicyItemEffective entity;
        if (dto.getId() != null) {
            entity = repo.findByCompanyIdAndIdAndStatus(ctx.getCompanyId(), dto.getId(), 1)
                    .orElseThrow(() -> new EntityNotFoundException(PricePolicyItemEffective.class, dto.getId()));
            entity.setScope(dto.getScope());
            entity.setRefId(dto.getRefId());
            entity.setRefCode(dto.getRefCode());
            entity.setRefName(dto.getRefName());
            entity.setEffectiveType(dto.getEffectiveType());
            entity.setPeriodType(dto.getPeriodType());
            entity.setCustomFrom(dto.getCustomFrom());
            entity.setCustomTo(dto.getCustomTo());
            entity.setPriority(dto.getPriority() != null ? dto.getPriority() : 100);
            entity.setModifiedDate(now);
            entity.setUpdateBy(ctx.getRequester());
        } else {
            entity = PricePolicyItemEffective.builder()
                    .id(SnowflakeId.getInstance().nextId())
                    .companyId(ctx.getCompanyId())
                    .policyId(policyId)
                    .scope(dto.getScope())
                    .refId(dto.getRefId())
                    .refCode(dto.getRefCode())
                    .refName(dto.getRefName())
                    .effectiveType(dto.getEffectiveType())
                    .periodType(dto.getPeriodType())
                    .customFrom(dto.getCustomFrom())
                    .customTo(dto.getCustomTo())
                    .priority(dto.getPriority() != null ? dto.getPriority() : 100)
                    .createDate(now)
                    .modifiedDate(now)
                    .createBy(ctx.getRequester())
                    .updateBy(ctx.getRequester())
                    .status(1)
                    .build();
        }

        return PricePolicyItemEffectiveDTO.fromEntity(repo.save(entity));
    }

    @Transactional
    public void saveAll(RequestContext ctx, Long policyId, List<PricePolicyItemEffectiveDTO> dtos) {
        if (dtos == null || dtos.isEmpty()) return;
        for (PricePolicyItemEffectiveDTO dto : dtos) {
            save(ctx, policyId, dto);
        }
    }

    @Transactional
    public void deleteOne(RequestContext ctx, Long id) {
        PricePolicyItemEffective entity = repo.findByCompanyIdAndIdAndStatus(ctx.getCompanyId(), id, 1)
                .orElseThrow(() -> new EntityNotFoundException(PricePolicyItemEffective.class, id));
        entity.setStatus(0);
        entity.setModifiedDate(ctx.getRequestTime());
        entity.setUpdateBy(ctx.getRequester());
        repo.save(entity);
    }

    /**
     * Tìm cấu hình hiệu lực phù hợp nhất cho một item theo priority chain:
     * ITEM > ITEM_GROUP > CATEGORY > BRAND > INHERIT (null = dùng policy default)
     *
     * @param companyId  company
     * @param policyId   policy
     * @param itemCode     item cần tra
     * @param itemGroupId nhóm hàng
     * @param categoryId loại hàng
     * @param brandId    thương hiệu
     * @return DTO phù hợp nhất hoặc null nếu dùng policy default (INHERIT)
     */
    @Transactional(readOnly = true)
    public PricePolicyItemEffectiveDTO resolveForItem(Long companyId, Long policyId,
                                                      String itemCode, Long itemGroupId,
                                                      Long categoryId, Long brandId) {
        List<PricePolicyItemEffective> all =
                repo.findByCompanyIdAndPolicyIdAndStatus(companyId, policyId, 1);

        // Priority: ITEM first
        if (itemCode != null) {
            var match = all.stream()
                    .filter(e -> "ITEM".equals(e.getScope()) && itemCode.equals(e.getRefCode()))
                    .findFirst();
            if (match.isPresent()) return PricePolicyItemEffectiveDTO.fromEntity(match.get());
        }

        if (itemGroupId != null) {
            var match = all.stream()
                    .filter(e -> "ITEM_GROUP".equals(e.getScope()) && itemGroupId.equals(e.getRefId()))
                    .findFirst();
            if (match.isPresent()) return PricePolicyItemEffectiveDTO.fromEntity(match.get());
        }

        if (categoryId != null) {
            var match = all.stream()
                    .filter(e -> "CATEGORY".equals(e.getScope()) && categoryId.equals(e.getRefId()))
                    .findFirst();
            if (match.isPresent()) return PricePolicyItemEffectiveDTO.fromEntity(match.get());
        }

        if (brandId != null) {
            var match = all.stream()
                    .filter(e -> "BRAND".equals(e.getScope()) && brandId.equals(e.getRefId()))
                    .findFirst();
            if (match.isPresent()) return PricePolicyItemEffectiveDTO.fromEntity(match.get());
        }

        return null; // INHERIT — dùng effectiveType của policy
    }
}
