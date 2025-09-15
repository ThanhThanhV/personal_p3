package com.xdp.so.event;

import java.util.Map;

public interface RequestEvent {
    String getApplication();
    String getType();
    void process(Map<String, Object> payload) throws Exception;
}
