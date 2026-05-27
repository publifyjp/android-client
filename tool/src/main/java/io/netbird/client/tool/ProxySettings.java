package io.netbird.client.tool;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

final class ProxySettings {
    enum Type {
        NONE,
        DIRECT,
        PAC_UNSUPPORTED
    }

    static final String HTTP_PROXY = "HTTP_PROXY";
    static final String HTTPS_PROXY = "HTTPS_PROXY";
    static final String NO_PROXY = "NO_PROXY";

    private final Type type;
    private final String source;
    private final String host;
    private final int port;
    private final List<String> exclusions;
    private final String pacUrl;

    private ProxySettings(Type type, String source, String host, int port, List<String> exclusions, String pacUrl) {
        this.type = Objects.requireNonNull(type);
        this.source = source == null ? "unknown" : source;
        this.host = host;
        this.port = port;
        this.exclusions = immutableExclusions(exclusions);
        this.pacUrl = pacUrl;
    }

    static ProxySettings none(String source) {
        return new ProxySettings(Type.NONE, source, null, -1, Collections.emptyList(), null);
    }

    static ProxySettings direct(String source, String host, int port, List<String> exclusions) {
        return new ProxySettings(Type.DIRECT, source, host, port, exclusions, null);
    }

    static ProxySettings pacUnsupported(String source, String pacUrl) {
        return new ProxySettings(Type.PAC_UNSUPPORTED, source, null, -1, Collections.emptyList(), pacUrl);
    }

    Type type() {
        return type;
    }

    String source() {
        return source;
    }

    boolean isDirect() {
        return type == Type.DIRECT && host != null && !host.isEmpty() && port > 0;
    }

    String proxyUrl() {
        if (!isDirect()) {
            return "";
        }
        return "http://" + formatHost(host) + ":" + port;
    }

    String noProxyValue() {
        return String.join(",", exclusions);
    }

    boolean hasNoProxyValue() {
        return !exclusions.isEmpty();
    }

    boolean hasSameEnvironment(ProxySettings other) {
        if (other == null) {
            return false;
        }
        return Objects.equals(proxyUrl(), other.proxyUrl())
                && Objects.equals(noProxyValue(), other.noProxyValue());
    }

    String logValue() {
        switch (type) {
            case DIRECT:
                String value = redactCredentials(proxyUrl());
                if (hasNoProxyValue()) {
                    value += " no_proxy=" + noProxyValue();
                }
                return value;
            case PAC_UNSUPPORTED:
                return "PAC unsupported: " + redactCredentials(pacUrl == null ? "" : pacUrl);
            case NONE:
            default:
                return "none";
        }
    }

    private static List<String> immutableExclusions(List<String> exclusions) {
        if (exclusions == null || exclusions.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> sanitized = new ArrayList<>();
        for (String exclusion : exclusions) {
            if (exclusion == null) {
                continue;
            }
            String trimmed = exclusion.trim();
            if (!trimmed.isEmpty()) {
                sanitized.add(trimmed);
            }
        }
        return Collections.unmodifiableList(sanitized);
    }

    private static String formatHost(String host) {
        if (host.indexOf(':') >= 0 && !host.startsWith("[") && !host.endsWith("]")) {
            return "[" + host + "]";
        }
        return host;
    }

    private static String redactCredentials(String value) {
        int schemeEnd = value.indexOf("://");
        if (schemeEnd < 0) {
            return value;
        }

        int userInfoStart = schemeEnd + 3;
        int at = value.indexOf('@', userInfoStart);
        if (at < 0) {
            return value;
        }

        return value.substring(0, userInfoStart) + "***:***@" + value.substring(at + 1);
    }
}
