package com.bytebrain.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "auth")
public interface AuthConfig {
    @WithDefault("PT15M")
    String accessTokenTtl(); // ISO-8601 duration

    @WithDefault("P30D")
    String refreshTokenTtl(); // ISO-8601 duration
}

