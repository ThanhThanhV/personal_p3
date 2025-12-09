package com.xdp.so.dto;

import com.xdp.so.model.LogSyncData;

public record LogSyncDataRecord<H>(H result, LogSyncData logSyncData) {

}
