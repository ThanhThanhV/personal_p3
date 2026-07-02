package com.xdp.scm_so.sdk.api;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.SoHeaderDTO;
import com.xdp.scm_so.sdk.request.SoHeaderSearch;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Set;

@Service
public class SharedSoHeaderAPI extends XDPAbstractApiClient {

    @Value("${nspace.service.scm-so.URL:nothing}")
    private String scmSoServiceURL;

    @Value("${nspace.service.scm-so.key:nothing}")
    private String scmSoServiceKey;

    public SharedSoHeaderAPI(RestClient restClient) {
        super(restClient);
    }

    private HttpHeaders createHeader(RequestContext context) {
        return createDefaultHeaders(context, scmSoServiceKey);
    }

    public SoHeaderDTO getByCode(RequestContext context, String code) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .pathSegment("so-header", "get-by-code", code)
                .toUriString();

        return exchange(URI, HttpMethod.GET, null, createHeader(context), new ParameterizedTypeReference<>() {
                }, false
        );
    }

    public List<SoHeaderDTO> getByCodes(RequestContext context, Set<String> codes) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/so-header/get-by-codes")
                .toUriString();

        return exchange(URI, HttpMethod.POST, codes, createHeader(context), new ParameterizedTypeReference<>() {
                }, false
        );
    }

    public List<SoHeaderDTO> searchWithDetails(RequestContext context, SoHeaderSearch search) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/so-header/search-with-details")
                .toUriString();

        return exchange(URI, HttpMethod.POST, search, createHeader(context), new ParameterizedTypeReference<>() {
                }, false
        );
    }

}
