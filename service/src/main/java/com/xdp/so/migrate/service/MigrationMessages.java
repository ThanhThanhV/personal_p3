package com.xdp.so.migrate.service;

import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Bundle riêng của migrate; xóa package/resource này không tác động message nghiệp vụ runtime. */
@Component
public class MigrationMessages {
    private final ResourceBundleMessageSource source;

    public MigrationMessages() {
        source = new ResourceBundleMessageSource();
        source.setBasename("migrate/ref-usage");
        source.setDefaultEncoding("UTF-8");
        source.setDefaultLocale(Locale.ENGLISH);
        source.setFallbackToSystemLocale(false);
    }

    public String text(String key, Object... args) {
        return source.getMessage(key, args, LocaleContextHolder.getLocale());
    }
}
