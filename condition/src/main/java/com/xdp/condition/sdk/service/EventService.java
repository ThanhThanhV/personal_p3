package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.HttpUtils;
import com.xdp.lib.utils.MapperUtils;
import io.vertx.core.json.JsonObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class EventService {

    @Value("${nspace.service.event-builder.URL}")
    private String eventServiceUrl;

    @Value("${nspace.service.event-builder.headers:}")
    private String eventServiceHeaders;

    protected HttpHeaders createHeader(RequestContext context) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("cid", String.valueOf(context.getCompanyId()));
        headers.set("uid", context.getRequester());

        if (eventServiceHeaders != null && !eventServiceHeaders.isBlank()) {
            JsonObject configs = new JsonObject(eventServiceHeaders);
            String key = configs.getString("key");
            if (key != null && !key.isBlank()) {
                headers.set("key", key);
            }
        }

        return headers;
    }

    private Object getByCodeRaw(
            RequestContext context,
            String configCode,
            JsonObject payload
    ) throws Exception {
        HttpHeaders httpHeaders = createHeader(context);
        HttpEntity<?> httpEntity = HttpUtils.createRequestEntity(
                HttpMethod.POST,
                httpHeaders,
                payload
        );

        String url = eventServiceUrl + "/gather/get/byCode/" + configCode;

        return HttpUtils.internalRequest(
                url,
                HttpMethod.POST,
                httpEntity,
                Object.class
        ).getData();
    }

    private List<Object> getByCodeAsList(
            RequestContext context,
            String configCode,
            JsonObject payload
    ) throws Exception {
        Object data = getByCodeRaw(context, configCode, payload);
        return normalizeToList(data);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> fetchPriceData(
            RequestContext context,
            String sourceCode,
            JsonObject payload
    ) throws Exception {
        return getByCodeAsList(context, sourceCode, payload)
                .stream()
                .map(item -> (Map<String, Object>) item)
                .toList();
    }

    public List<ConditionDTO> getListConditionByEvenCode(
            RequestContext context,
            String configCode
    ) throws Exception {
        return getByCodeAsList(context, configCode, null)
                .stream()
                .map(item -> MapperUtils.map(item, ConditionDTO.class))
                .toList();
    }

    private List<Object> normalizeToList(Object data) {
        switch (data) {
            case null -> {
                return List.of();
            }

            // Case 1: data là list
            case List<?> list -> {
                return list.stream()
                        .map(item -> (Object) item)
                        .toList();
            }

            // Case 2: data là page dạng { content: [...] }
            case Map<?, ?> map -> {
                Object content = map.get("content");

                if (content instanceof List<?> list) {
                    return list.stream()
                            .map(item -> (Object) item)
                            .toList();
                }

                // Case 3: data là object đơn
                return List.of(map);

                // Case 3: data là object đơn
            }
            default -> {
            }
        }

        // Case 4: data là primitive String, Number, Boolean...
        return List.of(data);
    }

}