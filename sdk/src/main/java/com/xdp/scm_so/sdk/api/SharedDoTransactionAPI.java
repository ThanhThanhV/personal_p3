package com.xdp.scm_so.sdk.api;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.DoTransactionDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Set;

@Service
public class SharedDoTransactionAPI extends XDPAbstractApiClient {

    @Value("${nspace.service.scm-so.URL:nothing}")
    private String scmSoServiceURL;

    @Value("${nspace.service.scm-so.key:nothing}")
    private String scmSoServiceKey;

    public SharedDoTransactionAPI(RestTemplateBuilder builder) {
        super(builder);
    }

    private HttpHeaders createHeader(RequestContext context) {
        return createDefaultHeaders(context, scmSoServiceKey);
    }

    public List<DoTransactionDTO> getByHeaderId(Long cid, String uid, Long headerId) {
        String URI = UriComponentsBuilder
                .fromHttpUrl(this.scmSoServiceURL)
                .pathSegment("do-transaction", "by-header", String.valueOf(headerId))
                .toUriString();

        return exchange(URI, HttpMethod.GET, null, createHeader(RequestContext.of(cid, uid)), new ParameterizedTypeReference<>() {
                }, false
        );
    }

    public List<DoTransactionDTO> getByHeaderCode(Long cid, String uid, String headerCode) {
        String URI = UriComponentsBuilder
                .fromHttpUrl(this.scmSoServiceURL)
                .pathSegment("do-transaction", "by-header", String.valueOf(headerCode))
                .toUriString();

        return exchange(URI, HttpMethod.GET, null, createHeader(RequestContext.of(cid, uid)), new ParameterizedTypeReference<>() {
                }, false
        );
    }

    public DoTransactionDTO getByCode(Long cid, String uid, String code) {
        String URI = UriComponentsBuilder
                .fromHttpUrl(this.scmSoServiceURL)
                .pathSegment("do-transaction", "get-by-code", code)
                .toUriString();

        return exchange(URI, HttpMethod.GET, null, createHeader(RequestContext.of(cid, uid)), new ParameterizedTypeReference<>() {
                }, false
        );
    }

    public List<DoTransactionDTO> getByIds(Long cid, String uid, Set<String> ids) {
        String URI = UriComponentsBuilder
                .fromHttpUrl(this.scmSoServiceURL)
                .path("/do-transaction/get-by-ids")
                .toUriString();

        return exchange(URI, HttpMethod.POST, ids, createHeader(RequestContext.of(cid, uid)), new ParameterizedTypeReference<>() {
                }, false
        );
    }

    public List<DoTransactionDTO> getByCodes(Long cid, String uid, Set<String> codes) {
        String URI = UriComponentsBuilder
                .fromHttpUrl(this.scmSoServiceURL)
                .path("/do-transaction/get-by-codes")
                .toUriString();

        return exchange(URI, HttpMethod.POST, codes, createHeader(RequestContext.of(cid, uid)), new ParameterizedTypeReference<>() {
                }, false
        );
    }

}
