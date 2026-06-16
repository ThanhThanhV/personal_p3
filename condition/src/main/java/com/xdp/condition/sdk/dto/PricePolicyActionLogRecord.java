package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricePolicyActionLog;

public record PricePolicyActionLogRecord<H>(H result, PricePolicyActionLog log) {}
