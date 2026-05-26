package io.netbird.client.tool;

import io.netbird.gomobile.android.Android;
import io.netbird.gomobile.android.EnvList;

public class EnvVarPackager {
    interface EnvironmentWriter {
        void put(String key, String value);
    }

    public static EnvList getEnvironmentVariables(Preferences preferences) {
        return getEnvironmentVariables(preferences, ProxySettings.none("not resolved"));
    }

    static EnvList getEnvironmentVariables(Preferences preferences, ProxySettings proxySettings) {
        return getEnvironmentVariables(preferences.isConnectionForceRelayed(), proxySettings);
    }

    static EnvList getEnvironmentVariables(boolean connectionForceRelayed, ProxySettings proxySettings) {
        var envList = new EnvList();

        envList.put(Android.getEnvKeyNBForceRelay(), String.valueOf(connectionForceRelayed));
        appendProxyEnvironment(envList::put, proxySettings);

        return envList;
    }

    static void appendProxyEnvironment(EnvironmentWriter writer, ProxySettings proxySettings) {
        String httpProxy = "";
        String httpsProxy = "";
        String noProxy = "";
        if (proxySettings != null && proxySettings.isDirect()) {
            String proxyUrl = proxySettings.proxyUrl();
            httpProxy = proxyUrl;
            httpsProxy = proxyUrl;
            noProxy = proxySettings.noProxyValue();
        }
        writer.put(ProxySettings.HTTP_PROXY, httpProxy);
        writer.put(ProxySettings.HTTPS_PROXY, httpsProxy);
        writer.put(ProxySettings.NO_PROXY, noProxy);
    }
}
