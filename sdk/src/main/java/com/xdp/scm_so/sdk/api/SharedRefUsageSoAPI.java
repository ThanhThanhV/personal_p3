package com.xdp.scm_so.sdk.api;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

@Service
public class SharedRefUsageSoAPI extends XDPAbstractApiClient {

    @Value("${nspace.service.scm-so.URL:nothing}")
    private String scmSoServiceURL;

    @Value("${nspace.service.scm-so.key:nothing}")
    private String scmSoServiceKey;

    public SharedRefUsageSoAPI(RestClient restClient) {
        super(restClient);
    }

    private HttpHeaders createHeader(RequestContext context) {
        return createDefaultHeaders(context, scmSoServiceKey);
    }

    public void recordInvoiceUsages(RequestContext context, List<RefUsageSoDTO> DTOs) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/ref-usage/invoice/record")
                .toUriString();

        exchange(URI, HttpMethod.POST, DTOs, createHeader(context));
    }

    public void releaseInvoiceUsages(RequestContext context, List<RefUsageSoDTO> DTOs) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/ref-usage/invoice/release")
                .toUriString();

        exchange(URI, HttpMethod.PUT, DTOs, createHeader(context));
    }

    public void processSaveOther(RequestContext context, List<RefUsageSoDTO> DTOs) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/ref-usage/process-save/other")
                .toUriString();

        exchange(URI, HttpMethod.POST, DTOs, createHeader(context));
    }

    public void processCancelOther(RequestContext context, List<RefUsageSoDTO> DTOs) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/ref-usage/process-cancel/other")
                .toUriString();

        exchange(URI, HttpMethod.PUT, DTOs, createHeader(context));
    }

}
