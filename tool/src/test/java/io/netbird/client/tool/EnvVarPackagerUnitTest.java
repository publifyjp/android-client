package io.netbird.client.tool;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class EnvVarPackagerUnitTest {
    @Test
    public void shouldClearProxyEnvironmentWhenProxyIsAbsent() {
        Map<String, String> env = new HashMap<>();

        EnvVarPackager.appendProxyEnvironment(env::put, ProxySettings.none("test"));

        assertEquals("", env.get(ProxySettings.HTTP_PROXY));
        assertEquals("", env.get(ProxySettings.HTTPS_PROXY));
        assertEquals("", env.get(ProxySettings.NO_PROXY));
    }

    @Test
    public void shouldSetHttpAndHttpsProxyForDirectProxy() {
        var proxySettings = ProxySettings.direct(
                "wifi active",
                "172.16.0.94",
                8080,
                Arrays.asList("localhost", "*.internal"));

        Map<String, String> env = new HashMap<>();
        EnvVarPackager.appendProxyEnvironment(env::put, proxySettings);

        assertEquals("http://172.16.0.94:8080", env.get(ProxySettings.HTTP_PROXY));
        assertEquals("http://172.16.0.94:8080", env.get(ProxySettings.HTTPS_PROXY));
        assertEquals("localhost,*.internal", env.get(ProxySettings.NO_PROXY));
    }

    @Test
    public void shouldClearNoProxyForDirectProxyWithoutExclusions() {
        var proxySettings = ProxySettings.direct(
                "wifi active",
                "172.16.0.94",
                8080,
                Collections.emptyList());

        Map<String, String> env = new HashMap<>();
        EnvVarPackager.appendProxyEnvironment(env::put, proxySettings);

        assertEquals("http://172.16.0.94:8080", env.get(ProxySettings.HTTP_PROXY));
        assertEquals("http://172.16.0.94:8080", env.get(ProxySettings.HTTPS_PROXY));
        assertEquals("", env.get(ProxySettings.NO_PROXY));
    }

    @Test
    public void shouldClearProxyEnvironmentForPac() {
        var proxySettings = ProxySettings.pacUnsupported("wifi active", "http://proxy.example/proxy.pac");

        Map<String, String> env = new HashMap<>();
        EnvVarPackager.appendProxyEnvironment(env::put, proxySettings);

        assertEquals("", env.get(ProxySettings.HTTP_PROXY));
        assertEquals("", env.get(ProxySettings.HTTPS_PROXY));
        assertEquals("", env.get(ProxySettings.NO_PROXY));
    }
}
