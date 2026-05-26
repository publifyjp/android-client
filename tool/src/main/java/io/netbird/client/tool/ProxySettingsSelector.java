package io.netbird.client.tool;

import java.util.List;

final class ProxySettingsSelector {
    private ProxySettingsSelector() {
    }

    static ProxySettings select(List<ProxyNetworkCandidate> candidates) {
        ProxySettings activeNetworkSettings = null;
        ProxySettings firstEligibleNoProxy = null;
        ProxySettings firstEligiblePac = null;
        boolean activeNetworkIsVpn = false;

        for (ProxyNetworkCandidate candidate : candidates) {
            if (candidate.isActive()) {
                activeNetworkSettings = candidate.proxySettings();
                activeNetworkIsVpn = candidate.isActiveVpn();
            }

            if (!candidate.isEligibleProxySource()) {
                continue;
            }

            ProxySettings settings = candidate.proxySettings();
            if (candidate.isActive()) {
                return settings;
            }

            if (activeNetworkIsVpn && settings.isDirect()) {
                return settings;
            }

            if (settings.type() == ProxySettings.Type.PAC_UNSUPPORTED && firstEligiblePac == null) {
                firstEligiblePac = settings;
            }

            if (firstEligibleNoProxy == null) {
                firstEligibleNoProxy = settings;
            }
        }

        if (activeNetworkSettings != null && !activeNetworkIsVpn) {
            return activeNetworkSettings;
        }
        if (firstEligiblePac != null) {
            return firstEligiblePac;
        }
        if (firstEligibleNoProxy != null) {
            return firstEligibleNoProxy;
        }
        return ProxySettings.none("no eligible Wi-Fi/Ethernet network");
    }
}
