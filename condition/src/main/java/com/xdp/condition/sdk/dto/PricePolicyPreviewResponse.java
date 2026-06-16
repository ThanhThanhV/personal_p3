package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.utils.ConditionConstants;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@Builder
public class PricePolicyPreviewResponse {
    private String policyCode;
    @Builder.Default
    private String runType = ConditionConstants.RUN_TYPE_PREVIEW;
    private int totalCount;
    private int successCount;
    private int errorCount;
    private Map<String, Object> resolvedPayload;
    private List<PreviewLineResult> lines;
}
