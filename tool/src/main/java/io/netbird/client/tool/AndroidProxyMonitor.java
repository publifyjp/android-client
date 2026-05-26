package io.netbird.client.tool;

import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.LinkProperties;
import android.util.Log;

import androidx.annotation.NonNull;

class AndroidProxyMonitor {
    private static final String LOGTAG = AndroidProxyMonitor.class.getSimpleName();

    private final ConnectivityManager connectivityManager;
    private final AndroidProxyResolver proxyResolver;
    private final ConnectivityManager.NetworkCallback networkCallback;
    private Runnable proxyChangeListener;
    private ProxySettings currentSettings;
    private boolean registered;

    AndroidProxyMonitor(ConnectivityManager connectivityManager, AndroidProxyResolver proxyResolver) {
        this.connectivityManager = connectivityManager;
        this.proxyResolver = proxyResolver;
        this.networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                evaluateChange("network available");
            }

            @Override
            public void onLost(@NonNull Network network) {
                evaluateChange("network lost");
            }

            @Override
            public void onCapabilitiesChanged(@NonNull Network network,
                                              @NonNull NetworkCapabilities networkCapabilities) {
                evaluateChange("network capabilities changed");
            }

            @Override
            public void onLinkPropertiesChanged(@NonNull Network network,
                                                @NonNull LinkProperties linkProperties) {
                evaluateChange("link properties changed");
            }
        };
    }

    void setProxyChangeListener(Runnable proxyChangeListener) {
        this.proxyChangeListener = proxyChangeListener;
    }

    synchronized void register() {
        if (registered || connectivityManager == null) {
            return;
        }

        currentSettings = proxyResolver.resolve();

        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
                .build();
        connectivityManager.registerNetworkCallback(request, networkCallback);
        registered = true;
    }

    synchronized void unregister() {
        if (!registered || connectivityManager == null) {
            return;
        }

        try {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        } catch (Exception e) {
            Log.e(LOGTAG, "failed to unregister proxy network callback", e);
        } finally {
            registered = false;
        }
    }

    private void evaluateChange(String reason) {
        Runnable listenerToNotify = null;
        synchronized (this) {
            ProxySettings nextSettings = proxyResolver.resolve();
            if (currentSettings == null) {
                currentSettings = nextSettings;
                return;
            }

            if (!currentSettings.hasSameEnvironment(nextSettings)) {
                Log.d(LOGTAG, "effective proxy changed due to " + reason
                        + ": " + currentSettings.logValue() + " -> " + nextSettings.logValue());
                currentSettings = nextSettings;
                listenerToNotify = proxyChangeListener;
            } else {
                currentSettings = nextSettings;
            }
        }

        if (listenerToNotify != null) {
            listenerToNotify.run();
        }
    }
}
