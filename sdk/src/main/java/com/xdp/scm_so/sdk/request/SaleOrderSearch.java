package com.xdp.scm_so.sdk.request;

import lombok.*;

import java.util.Date;
import java.util.List;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaleOrderSearch {

    @Builder.Default
    private String keyword = "#";
    @Builder.Default
    private List<String> soTypes = List.of("#");
    private Date fromDate;
    private Date toDate;
    @Builder.Default
    private List<Integer> statuses = List.of(-1);
    @Builder.Default
    private Integer statusWork = -1;

}
