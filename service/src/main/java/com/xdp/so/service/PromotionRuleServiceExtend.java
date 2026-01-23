package com.xdp.so.service;

import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.condition.sdk.dto.PromotionScore;
import com.xdp.condition.sdk.service.PromotionRuleService;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.MapperUtils;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.model.SoHeader;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PromotionRuleServiceExtend  {

    @Autowired
    PromotionRuleService service;

    public Map<Long, PromotionRuleDTO> getPromotionRuleBySoHeaderId(RequestContext context, SoHeader soHeader) {
        Map<String, Object> data = soHeader.getData();
        if (data == null) data = new HashMap<>();
        Map<String, Object> dataSo = MapUtils.toMap(soHeader);
        dataSo.remove("data");
        MapperUtils.copy(data, dataSo);
        return getPromotionRule(context, dataSo);
    }

    public Map<Long, PromotionRuleDTO> getPromotionRule(RequestContext context, Map<String, Object> request) {
        if (request == null) request = new HashMap<>();
        List<PromotionScore> promotionScores = service.getPriority(context, request);
        Map<Long, PromotionScore> promotionScoreMap = promotionScores.stream().collect(Collectors.toMap(PromotionScore::getPromotionRuleId, p -> p));
        return service.getByIds(context, new ArrayList<>(promotionScoreMap.keySet())).stream().peek(p -> {
            p.setScore(promotionScoreMap.get(p.getId()).getScore());
            p.setPromotionScore(promotionScoreMap.get(p.getId()));
        }).collect(Collectors.toMap(PromotionRuleDTO::getId, p -> p));
    }
}
