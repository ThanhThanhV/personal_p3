package com.xdp.scm_so.sdk.api;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
import com.xdp.scm_so.sdk.dto.request.SoRequest;
import com.xdp.scm_so.sdk.dto.response.SoResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

@Service
public class SharedSoTransactionAPI extends XDPAbstractApiClient {

    @Value("${nspace.service.scm-so.URL:nothing}")
    private String scmSoServiceURL;

    @Value("${nspace.service.scm-so.key:nothing}")
    private String scmSoServiceKey;

    public SharedSoTransactionAPI(RestTemplateBuilder builder) {
        super(builder);
    }

    private HttpHeaders createHeader(RequestContext context) {
        return createDefaultHeaders(context, scmSoServiceKey);
    }

    public List<SoTransactionDTO> getBySoHeaderId(Long cid, String uid, Long soHeaderId) {
        String URI = UriComponentsBuilder
                .fromHttpUrl(this.scmSoServiceURL)
                .pathSegment("so-transaction", "by-header", String.valueOf(soHeaderId))
                .toUriString();

        return exchange(URI, HttpMethod.GET, null, createHeader(RequestContext.of(cid, uid)), new ParameterizedTypeReference<>() {
                }, false
        );
    }

    public List<SoTransactionDTO> getBySoHeaderCode(Long cid, String uid, String soHeaderCode) {
        String URI = UriComponentsBuilder
                .fromHttpUrl(this.scmSoServiceURL)
                .pathSegment("so-transaction", "by-header", String.valueOf(soHeaderCode))
                .toUriString();

        return exchange(URI, HttpMethod.GET, null, createHeader(RequestContext.of(cid, uid)), new ParameterizedTypeReference<>() {
                }, false
        );
    }

    public SoResponse getListBy(Long cid, String uid, SoRequest request) {
        String URI = UriComponentsBuilder
                .fromHttpUrl(this.scmSoServiceURL)
                .path("/so-transaction/by-header/list-by")
                .toUriString();

        return exchange(URI, HttpMethod.POST, request, createHeader(RequestContext.of(cid, uid)), new ParameterizedTypeReference<>() {
                }, false
        );
    }

}
