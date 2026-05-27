package io.netbird.client.tool;

import java.util.List;

final class ProxySettingsSelector {
    private ProxySettingsSelector() {
    }

    static ProxySettings select(List<ProxyNetworkCandidate> candidates) {
        boolean sawActiveNetwork = false;
        boolean activeNetworkIsVpn = false;
        ProxyNetworkCandidate bestEligibleDirect = null;
        ProxyNetworkCandidate bestEligiblePac = null;
        ProxyNetworkCandidate bestEligibleNoProxy = null;

        for (ProxyNetworkCandidate candidate : candidates) {
            if (candidate.isActive()) {
                sawActiveNetwork = true;
                activeNetworkIsVpn = candidate.isActiveVpn();
            }

            if (!candidate.isEligibleProxySource()) {
                continue;
            }

            ProxySettings settings = candidate.proxySettings();
            if (candidate.isActive()) {
                return settings;
            }

            if (settings.isDirect()) {
                if (isPreferredLowerNetwork(candidate, bestEligibleDirect)) {
                    bestEligibleDirect = candidate;
                }
                continue;
            }

            if (settings.type() == ProxySettings.Type.PAC_UNSUPPORTED) {
                if (isPreferredLowerNetwork(candidate, bestEligiblePac)) {
                    bestEligiblePac = candidate;
                }
                continue;
            }

            if (isPreferredLowerNetwork(candidate, bestEligibleNoProxy)) {
                bestEligibleNoProxy = candidate;
            }
        }

        if (sawActiveNetwork && !activeNetworkIsVpn) {
            return ProxySettings.none("active network is not an eligible Wi-Fi/Ethernet proxy source");
        }
        if (bestEligibleDirect != null) {
            return bestEligibleDirect.proxySettings();
        }
        if (bestEligiblePac != null) {
            return bestEligiblePac.proxySettings();
        }
        if (bestEligibleNoProxy != null) {
            return bestEligibleNoProxy.proxySettings();
        }
        return ProxySettings.none("no eligible Wi-Fi/Ethernet network");
    }

    private static boolean isPreferredLowerNetwork(ProxyNetworkCandidate candidate,
                                                   ProxyNetworkCandidate currentBest) {
        return currentBest == null
                || candidate.lowerNetworkPriority() < currentBest.lowerNetworkPriority();
    }
}
