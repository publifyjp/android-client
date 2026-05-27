package io.netbird.client.ui.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import org.junit.Rule;
import org.junit.Test;

import io.netbird.gomobile.android.EnvList;
import io.netbird.gomobile.android.ErrListener;
import io.netbird.gomobile.android.SSOListener;

public class ChangeServerFragmentViewModelUnitTest {
    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private static final String CONFIG_PATH = "/tmp/netbird-config.json";
    private static final String DEVICE_NAME = "test-device";
    private static final String MANAGEMENT_URL = "https://netbird.example.com";
    private static final String SETUP_KEY = "123e4567-e89b-12d3-a456-426614174000";

    @Test
    public void changeManagementServerAddressPassesEnvironmentToSsoCheck() {
        EnvList envList = null;
        CountingEnvironmentProvider environmentProvider = new CountingEnvironmentProvider(envList);
        RecordingAuthClient authClient = new RecordingAuthClient();
        var viewModel = newViewModel(environmentProvider, authClient);

        viewModel.changeManagementServerAddress(MANAGEMENT_URL);

        assertEquals(1, environmentProvider.callCount);
        assertSame(envList, authClient.ssoEnvList);
    }

    @Test
    public void loginWithSetupKeyPassesEnvironmentToSetupKeyLogin() {
        EnvList envList = null;
        CountingEnvironmentProvider environmentProvider = new CountingEnvironmentProvider(envList);
        RecordingAuthClient authClient = new RecordingAuthClient();
        var viewModel = newViewModel(environmentProvider, authClient);

        viewModel.loginWithSetupKey(MANAGEMENT_URL, SETUP_KEY);

        assertEquals(1, environmentProvider.callCount);
        assertSame(envList, authClient.setupKeyEnvList);
        assertEquals(SETUP_KEY, authClient.setupKey);
        assertEquals(DEVICE_NAME, authClient.deviceName);
    }

    private ChangeServerFragmentViewModel newViewModel(
            CountingEnvironmentProvider environmentProvider,
            RecordingAuthClient authClient
    ) {
        return new ChangeServerFragmentViewModel(
                CONFIG_PATH,
                DEVICE_NAME,
                () -> {
                },
                environmentProvider,
                (configFilePath, managementServerAddress) -> authClient
        );
    }

    private static class CountingEnvironmentProvider implements ChangeServerFragmentViewModel.EnvironmentProvider {
        private final EnvList envList;
        private int callCount;

        private CountingEnvironmentProvider(EnvList envList) {
            this.envList = envList;
        }

        @Override
        public EnvList getEnvironmentVariables() {
            callCount++;
            return envList;
        }
    }

    private static class RecordingAuthClient implements ChangeServerFragmentViewModel.AuthClient {
        private EnvList ssoEnvList;
        private EnvList setupKeyEnvList;
        private String setupKey;
        private String deviceName;

        @Override
        public void saveConfigIfSSOSupportedWithEnv(SSOListener listener, EnvList envList) {
            ssoEnvList = envList;
        }

        @Override
        public void loginWithSetupKeyAndSaveConfigWithEnv(
                ErrListener listener,
                String setupKey,
                String deviceName,
                EnvList envList
        ) {
            this.setupKey = setupKey;
            this.deviceName = deviceName;
            setupKeyEnvList = envList;
        }
    }
}
