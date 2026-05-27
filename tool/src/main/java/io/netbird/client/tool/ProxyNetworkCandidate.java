package io.netbird.client.tool;

final class ProxyNetworkCandidate {
    enum Transport {
        WIFI,
        ETHERNET,
        CELLULAR,
        OTHER
    }

    private final boolean active;
    private final boolean hasInternet;
    private final boolean vpn;
    private final Transport transport;
    private final ProxySettings proxySettings;

    ProxyNetworkCandidate(boolean active, boolean hasInternet, boolean vpn,
                          Transport transport, ProxySettings proxySettings) {
        this.active = active;
        this.hasInternet = hasInternet;
        this.vpn = vpn;
        this.transport = transport;
        this.proxySettings = proxySettings;
    }

    boolean isActive() {
        return active;
    }

    boolean isActiveVpn() {
        return active && vpn;
    }

    boolean isEligibleProxySource() {
        return hasInternet && !vpn && (transport == Transport.WIFI || transport == Transport.ETHERNET);
    }

    int lowerNetworkPriority() {
        switch (transport) {
            case ETHERNET:
                return 0;
            case WIFI:
                return 1;
            case CELLULAR:
            case OTHER:
            default:
                return 2;
        }
    }

    ProxySettings proxySettings() {
        return proxySettings;
    }
}
