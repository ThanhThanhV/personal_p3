package com.xdp.so.service;

import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.utils.HttpUtils;
import com.xdp.lib.utils.MapperUtils;
import com.xdp.scm_so.sdk.dto.ConditionDTO;
import io.vertx.core.json.JsonObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EventService {

    @Value("${nspace.service.event-builder.URL}")
    public String EventServiceURL;
    @Value("${nspace.service.event-builder.headers}")
    public String EventServiceHeaders;

    private List<Object> getByCode(Long cid, String uid, String configCode, JsonObject payload) throws Exception {
        HttpHeaders httpHeaders = createHeader(cid, uid);
        HttpEntity<?> httpEntity = HttpUtils.createRequestEntity(HttpMethod.POST, httpHeaders, payload);
        var url = EventServiceURL + "/gather/get/byCode/" + configCode;
        return HttpUtils.internalRequest(url, HttpMethod.POST, httpEntity, List.class).getData();
    }

    public List<ConditionDTO> getListConditionByEvenCode(Long cid, String uid, String configCode) throws Exception {
        return getByCode(cid, uid, configCode, null).stream().map(item -> MapperUtils.map(item, ConditionDTO.class)).toList();
    }

    protected HttpHeaders createHeader(Long cid, String userId) {
        JsonObject configs = null;
        if (EventServiceHeaders != null) {
            configs = new JsonObject(this.EventServiceHeaders);
        }
        final HttpHeaders headers = new HttpHeaders();
        headers.set("uid", userId);
        headers.set("cid", String.valueOf(cid));
        if (configs != null && configs.getString("key") != null) {
            headers.set("key", configs.getString("key"));
        }
        return headers;
    }
}
