package com.xdp.so.service;

import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.utils.HttpUtils;
import io.vertx.core.json.JsonObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

@Service
public class EventService {

    @Value("${nspace.service.event-builder.URL}")
    public String EventServiceURL;
    @Value("${nspace.service.event-builder.headers}")
    public String EventServiceHeaders;

    public <T> BaseResponse<T> getByCode(Long cid, String uid, String configCode, JsonObject payload, Class<T> clazz) throws Exception {
        HttpHeaders httpHeaders = createHeader(cid, uid);
        HttpEntity<?> httpEntity = HttpUtils.createRequestEntity(HttpMethod.POST, httpHeaders, payload);
        var url = EventServiceURL + "/gather/get/byCode/" + configCode;
        return HttpUtils.internalRequest(url, HttpMethod.POST, httpEntity, clazz);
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
