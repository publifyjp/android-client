package io.netbird.client.tool;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class EnvVarPackagerUnitTest {
    @Test
    public void shouldKeepExistingBehaviorWhenProxyIsAbsent() {
        Map<String, String> env = new HashMap<>();

        EnvVarPackager.appendProxyEnvironment(env::put, ProxySettings.none("test"));

        assertFalse(env.containsKey(ProxySettings.HTTP_PROXY));
        assertFalse(env.containsKey(ProxySettings.HTTPS_PROXY));
        assertFalse(env.containsKey(ProxySettings.NO_PROXY));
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
    public void shouldNotSetProxyEnvironmentForPac() {
        var proxySettings = ProxySettings.pacUnsupported("wifi active", "http://proxy.example/proxy.pac");

        Map<String, String> env = new HashMap<>();
        EnvVarPackager.appendProxyEnvironment(env::put, proxySettings);

        assertFalse(env.containsKey(ProxySettings.HTTP_PROXY));
        assertFalse(env.containsKey(ProxySettings.HTTPS_PROXY));
        assertFalse(env.containsKey(ProxySettings.NO_PROXY));
    }
}
