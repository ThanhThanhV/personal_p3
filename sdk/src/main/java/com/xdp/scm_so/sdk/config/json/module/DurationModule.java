package com.xdp.scm_so.sdk.config.json.module;

import com.fasterxml.jackson.databind.module.SimpleModule;
import com.xdp.scm_so.sdk.config.json.deserializer.DurationDeserializer;
import com.xdp.scm_so.sdk.config.json.serializer.DurationSerializer;

import java.time.Duration;


public class DurationModule extends SimpleModule {

    public DurationModule() {
        super("DurationModule");

        addSerializer(
                Duration.class,
                new DurationSerializer()
        );

        addDeserializer(
                Duration.class,
                new DurationDeserializer()
        );
    }

}