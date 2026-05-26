package io.netbird.client.tool;

import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.ProxyInfo;
import android.net.Uri;
import android.util.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

class AndroidProxyResolver {
    private static final String LOGTAG = AndroidProxyResolver.class.getSimpleName();

    private final ConnectivityManager connectivityManager;

    AndroidProxyResolver(ConnectivityManager connectivityManager) {
        this.connectivityManager = connectivityManager;
    }

    ProxySettings resolve() {
        if (connectivityManager == null) {
            return ProxySettings.none("connectivity manager unavailable");
        }

        Network activeNetwork = connectivityManager.getActiveNetwork();
        Network[] networks = connectivityManager.getAllNetworks();
        List<ProxyNetworkCandidate> candidates = new ArrayList<>();

        if (networks != null) {
            for (Network network : networks) {
                ProxyNetworkCandidate candidate = toCandidate(network, network.equals(activeNetwork));
                if (candidate != null) {
                    candidates.add(candidate);
                }
            }
        }

        if (activeNetwork != null && !containsNetwork(networks, activeNetwork)) {
            ProxyNetworkCandidate candidate = toCandidate(activeNetwork, true);
            if (candidate != null) {
                candidates.add(candidate);
            }
        }

        ProxySettings settings = ProxySettingsSelector.select(candidates);
        Log.d(LOGTAG, "selected proxy source=" + settings.source() + " value=" + settings.logValue());
        return settings;
    }

    private ProxyNetworkCandidate toCandidate(Network network, boolean active) {
        NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
        if (capabilities == null) {
            return null;
        }

        LinkProperties linkProperties = connectivityManager.getLinkProperties(network);
        ProxyNetworkCandidate.Transport transport = transport(capabilities);
        boolean hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        boolean vpn = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN);
        String source = network + " " + transportName(transport) + (active ? " active" : "");
        ProxySettings settings = fromLinkProperties(source, linkProperties);

        return new ProxyNetworkCandidate(active, hasInternet, vpn, transport, settings);
    }

    static ProxySettings fromLinkProperties(String source, LinkProperties linkProperties) {
        if (linkProperties == null) {
            return ProxySettings.none(source);
        }
        return fromProxyInfo(source, linkProperties.getHttpProxy());
    }

    static ProxySettings fromProxyInfo(String source, ProxyInfo proxyInfo) {
        if (proxyInfo == null) {
            return ProxySettings.none(source);
        }

        Uri pacFileUrl = proxyInfo.getPacFileUrl();
        if (pacFileUrl != null && !Uri.EMPTY.equals(pacFileUrl) && !pacFileUrl.toString().isEmpty()) {
            return ProxySettings.pacUnsupported(source, pacFileUrl.toString());
        }

        String host = proxyInfo.getHost();
        int port = proxyInfo.getPort();
        if (host == null || host.isEmpty() || port <= 0) {
            return ProxySettings.none(source);
        }

        String[] exclusionList = proxyInfo.getExclusionList();
        List<String> exclusions = exclusionList == null
                ? Collections.emptyList()
                : Arrays.asList(exclusionList);
        return ProxySettings.direct(source, host, port, exclusions);
    }

    private static boolean containsNetwork(Network[] networks, Network expected) {
        if (networks == null || expected == null) {
            return false;
        }
        for (Network network : networks) {
            if (expected.equals(network)) {
                return true;
            }
        }
        return false;
    }

    private static ProxyNetworkCandidate.Transport transport(NetworkCapabilities capabilities) {
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return ProxyNetworkCandidate.Transport.WIFI;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return ProxyNetworkCandidate.Transport.ETHERNET;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            return ProxyNetworkCandidate.Transport.CELLULAR;
        }
        return ProxyNetworkCandidate.Transport.OTHER;
    }

    private static String transportName(ProxyNetworkCandidate.Transport transport) {
        switch (transport) {
            case WIFI:
                return "Wi-Fi";
            case ETHERNET:
                return "Ethernet";
            case CELLULAR:
                return "Cellular";
            case OTHER:
            default:
                return "Other";
        }
    }
}
