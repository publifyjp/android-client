package io.netbird.client.tool;

import android.content.Context;
import android.net.ConnectivityManager;

import io.netbird.gomobile.android.EnvList;

public final class AndroidProxyEnvironment {
    private AndroidProxyEnvironment() {
    }

    public static EnvList getEnvironmentVariables(Context context) {
        Preferences preferences = new Preferences(context);
        ConnectivityManager connectivityManager =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        ProxySettings proxySettings = new AndroidProxyResolver(connectivityManager).resolve();
        return EnvVarPackager.getEnvironmentVariables(preferences, proxySettings);
    }
}
