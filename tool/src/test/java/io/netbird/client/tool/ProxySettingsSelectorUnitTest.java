package io.netbird.client.tool;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class ProxySettingsSelectorUnitTest {
    @Test
    public void shouldSelectActiveWifiDirectProxy() {
        ProxySettings selected = ProxySettingsSelector.select(Arrays.asList(
                candidate(true, true, false, ProxyNetworkCandidate.Transport.WIFI,
                        ProxySettings.direct("active wifi", "172.16.0.94", 8080, Collections.emptyList())),
                candidate(false, true, false, ProxyNetworkCandidate.Transport.ETHERNET,
                        ProxySettings.direct("ethernet", "172.16.0.95", 8080, Collections.emptyList()))
        ));

        assertTrue(selected.isDirect());
        assertEquals("http://172.16.0.94:8080", selected.proxyUrl());
    }

    @Test
    public void shouldUseLowerWifiProxyWhenActiveNetworkIsVpn() {
        ProxySettings selected = ProxySettingsSelector.select(Arrays.asList(
                candidate(true, true, true, ProxyNetworkCandidate.Transport.OTHER,
                        ProxySettings.none("vpn active")),
                candidate(false, true, false, ProxyNetworkCandidate.Transport.WIFI,
                        ProxySettings.direct("lower wifi", "172.16.0.94", 8080, Collections.emptyList()))
        ));

        assertTrue(selected.isDirect());
        assertEquals("http://172.16.0.94:8080", selected.proxyUrl());
    }

    @Test
    public void shouldUseLowerDirectProxyWhenVpnActiveRegardlessOfCandidateOrder() {
        ProxySettings selected = ProxySettingsSelector.select(Arrays.asList(
                candidate(false, true, false, ProxyNetworkCandidate.Transport.WIFI,
                        ProxySettings.none("lower wifi")),
                candidate(false, true, false, ProxyNetworkCandidate.Transport.ETHERNET,
                        ProxySettings.direct("lower ethernet", "172.16.0.95", 8080, Collections.emptyList())),
                candidate(true, true, true, ProxyNetworkCandidate.Transport.OTHER,
                        ProxySettings.none("vpn active"))
        ));

        assertTrue(selected.isDirect());
        assertEquals("http://172.16.0.95:8080", selected.proxyUrl());
    }

    @Test
    public void shouldPreferEthernetDirectProxyOverWifiWhenVpnActive() {
        ProxySettings selected = ProxySettingsSelector.select(Arrays.asList(
                candidate(false, true, false, ProxyNetworkCandidate.Transport.WIFI,
                        ProxySettings.direct("lower wifi", "172.16.0.94", 8080, Collections.emptyList())),
                candidate(false, true, false, ProxyNetworkCandidate.Transport.ETHERNET,
                        ProxySettings.direct("lower ethernet", "172.16.0.95", 8080, Collections.emptyList())),
                candidate(true, true, true, ProxyNetworkCandidate.Transport.OTHER,
                        ProxySettings.none("vpn active"))
        ));

        assertTrue(selected.isDirect());
        assertEquals("http://172.16.0.95:8080", selected.proxyUrl());
    }

    @Test
    public void shouldNotUseInactiveProxyWhenActiveWifiHasNoProxy() {
        ProxySettings selected = ProxySettingsSelector.select(Arrays.asList(
                candidate(true, true, false, ProxyNetworkCandidate.Transport.WIFI,
                        ProxySettings.none("active wifi")),
                candidate(false, true, false, ProxyNetworkCandidate.Transport.ETHERNET,
                        ProxySettings.direct("ethernet", "172.16.0.95", 8080, Collections.emptyList()))
        ));

        assertFalse(selected.isDirect());
    }

    @Test
    public void shouldIgnoreCellularDirectProxy() {
        ProxySettings selected = ProxySettingsSelector.select(Arrays.asList(
                candidate(true, true, false, ProxyNetworkCandidate.Transport.CELLULAR,
                        ProxySettings.direct("active cellular", "172.16.0.93", 8080, Collections.emptyList())),
                candidate(false, true, false, ProxyNetworkCandidate.Transport.WIFI,
                        ProxySettings.direct("stale wifi", "172.16.0.94", 8080, Collections.emptyList()))
        ));

        assertFalse(selected.isDirect());
    }

    @Test
    public void shouldPreservePacAsUnsupportedWhenNoDirectProxyExists() {
        ProxySettings selected = ProxySettingsSelector.select(Collections.singletonList(
                candidate(false, true, false, ProxyNetworkCandidate.Transport.WIFI,
                        ProxySettings.pacUnsupported("wifi", "http://proxy.example/proxy.pac"))
        ));

        assertEquals(ProxySettings.Type.PAC_UNSUPPORTED, selected.type());
    }

    @Test
    public void shouldPreserveNoProxyExclusions() {
        ProxySettings selected = ProxySettingsSelector.select(Collections.singletonList(
                candidate(false, true, false, ProxyNetworkCandidate.Transport.ETHERNET,
                        ProxySettings.direct("ethernet", "172.16.0.94", 8080,
                                Arrays.asList("localhost", "*.internal")))
        ));

        assertEquals("localhost,*.internal", selected.noProxyValue());
    }

    private ProxyNetworkCandidate candidate(boolean active, boolean hasInternet, boolean vpn,
                                            ProxyNetworkCandidate.Transport transport,
                                            ProxySettings proxySettings) {
        return new ProxyNetworkCandidate(active, hasInternet, vpn, transport, proxySettings);
    }
}
