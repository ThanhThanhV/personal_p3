package com.xdp.so.dto.projection;

public interface TaskCountResponse {

    Long getCountAll();

    Long getCountPending();

    Long getCountApproved();

    Long getCountRequest();

}
