package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_so.sdk.dto.PCMItemPriceRequest;
import com.xdp.so.model.condition.PriceCondition;
import com.xdp.so.model.condition.PriceConditionMapping;
import com.xdp.so.repository.condition.PriceConditionMappingRepo;
import com.xdp.so.repository.condition.PriceConditionRepo;
import com.xdp.so.utils.ApplicationConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class PriceConditionMappingService {

    @Autowired
    private PriceConditionMappingRepo repo;
    @Autowired
    private PriceConditionRepo priceConditionRepo;

    public void saveMappingCondition(PriceCondition priceCondition) {
        Map<String, Object> config = priceCondition.getConfig();
        List<PriceConditionMapping> mappings = new ArrayList<>();
        if (config != null) {
            if (config.get("condition") != null && config.get("condition") instanceof Map<?, ?> mapCondition) {
                mapCondition.forEach((type, value) -> mappings.add(PriceConditionMapping.of(priceCondition.getCompanyId(), priceCondition.getCode(), ApplicationConstants.PriceConditionMappingType.condition.name(), type.toString(), value.toString())));
            }
        }
        repo.deleteByPriceConditionCode(priceCondition.getCompanyId(), priceCondition.getCode());
        repo.saveAll(mappings);
    }


}
