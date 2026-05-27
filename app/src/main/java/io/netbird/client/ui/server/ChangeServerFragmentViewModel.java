package io.netbird.client.ui.server;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.viewmodel.CreationExtras;
import androidx.lifecycle.viewmodel.ViewModelInitializer;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Optional;
import java.util.UUID;

import io.netbird.gomobile.android.Android;
import io.netbird.gomobile.android.Auth;
import io.netbird.gomobile.android.EnvList;
import io.netbird.gomobile.android.ErrListener;
import io.netbird.gomobile.android.SSOListener;

public class ChangeServerFragmentViewModel extends ViewModel {
    public interface Operation {
        void execute();
    }

    public interface EnvironmentProvider {
        EnvList getEnvironmentVariables();
    }

    interface AuthClient {
        void saveConfigIfSSOSupportedWithEnv(SSOListener listener, EnvList envList);

        void loginWithSetupKeyAndSaveConfigWithEnv(
                ErrListener listener,
                String setupKey,
                String deviceName,
                EnvList envList
        );
    }

    interface AuthFactory {
        AuthClient create(String configFilePath, String managementServerAddress) throws Exception;
    }

    private static class GomobileAuthClient implements AuthClient {
        private final Auth authenticator;

        GomobileAuthClient(Auth authenticator) {
            this.authenticator = authenticator;
        }

        @Override
        public void saveConfigIfSSOSupportedWithEnv(SSOListener listener, EnvList envList) {
            authenticator.saveConfigIfSSOSupportedWithEnv(listener, envList);
        }

        @Override
        public void loginWithSetupKeyAndSaveConfigWithEnv(
                ErrListener listener,
                String setupKey,
                String deviceName,
                EnvList envList
        ) {
            authenticator.loginWithSetupKeyAndSaveConfigWithEnv(listener, setupKey, deviceName, envList);
        }
    }

    private static class EnvironmentVariables {
        private final EnvList envList;

        EnvironmentVariables(EnvList envList) {
            this.envList = envList;
        }
    }

    private final MutableLiveData<ChangeServerFragmentUiState> uiState;
    private final String configFilePath;
    private final String deviceName;
    private final Operation stopEngineCommand;
    private final EnvironmentProvider environmentProvider;
    private final AuthFactory authFactory;

    public ChangeServerFragmentViewModel(String configFilePath, String deviceName,
                                         Operation stopEngineCommand,
                                         EnvironmentProvider environmentProvider) {
        this(configFilePath, deviceName, stopEngineCommand, environmentProvider,
                (path, managementServerAddress) -> new GomobileAuthClient(Android.newAuth(path, managementServerAddress)));
    }

    ChangeServerFragmentViewModel(String configFilePath, String deviceName,
                                  Operation stopEngineCommand,
                                  EnvironmentProvider environmentProvider,
                                  AuthFactory authFactory) {
        this.configFilePath = configFilePath;
        this.deviceName = deviceName;
        this.stopEngineCommand = stopEngineCommand;
        this.environmentProvider = requireEnvironmentProvider(environmentProvider);
        this.authFactory = authFactory;

        var state = new ChangeServerFragmentUiState.Builder()
                .isUiEnabled(true)
                .shouldDisplayWarningDialog(true)
                .build();
        this.uiState = new MutableLiveData<>(state);
    }

    private static EnvironmentProvider requireEnvironmentProvider(EnvironmentProvider environmentProvider) {
        if (environmentProvider == null) {
            return () -> {
                throw new IllegalStateException("Proxy environment provider is missing");
            };
        }
        return environmentProvider;
    }

    public static final CreationExtras.Key<String> CONFIG_FILE_PATH_KEY = new CreationExtras.Key<>() {};
    public static final CreationExtras.Key<String> DEVICE_NAME_KEY = new CreationExtras.Key<>() {};
    public static final CreationExtras.Key<Operation> STOP_ENGINE_COMMAND_KEY = new CreationExtras.Key<>() {};
    public static final CreationExtras.Key<EnvironmentProvider> ENVIRONMENT_PROVIDER_KEY = new CreationExtras.Key<>() {};

    static final ViewModelInitializer<ChangeServerFragmentViewModel> initializer = new ViewModelInitializer<>(
            ChangeServerFragmentViewModel.class,
            creationExtras -> {
                String configFilePath = creationExtras.get(CONFIG_FILE_PATH_KEY);
                String deviceName = creationExtras.get(DEVICE_NAME_KEY);
                Operation stopEngineOperation = creationExtras.get(STOP_ENGINE_COMMAND_KEY);
                EnvironmentProvider environmentProvider = creationExtras.get(ENVIRONMENT_PROVIDER_KEY);

                return new ChangeServerFragmentViewModel(configFilePath, deviceName,
                        stopEngineOperation, environmentProvider);
            }
    );

    private boolean isSetupKeyInvalid(String setupKey) {
        if (setupKey == null || setupKey.length() != 36) {
            return true;
        }

        try {
            UUID.fromString(setupKey);
        } catch (IllegalArgumentException e) {
            return true;
        }

        return false;
    }

    private boolean isUrlInvalid(String url) {
        if (!url.matches("^https?://.*")) return true;

        try {
            new URL(url);
            return false;
        } catch (MalformedURLException e) {
            return true;
        }

    }

    private Optional<AuthClient> getAuthenticator(String managementServerAddress) {
        try {
            return Optional.ofNullable(authFactory.create(configFilePath, managementServerAddress));
        } catch (Exception e) {
            emitErrorState(e);
            return Optional.empty();
        }
    }

    private Optional<EnvironmentVariables> getEnvironmentVariables() {
        try {
            return Optional.of(new EnvironmentVariables(environmentProvider.getEnvironmentVariables()));
        } catch (Exception e) {
            emitErrorState(e);
            return Optional.empty();
        }
    }

    private void emitSuccessState() {
        var state = new ChangeServerFragmentUiState.Builder()
                .isUiEnabled(false)
                .isOperationSuccessful(true)
                .build();

        uiState.postValue(state);
    }

    private void emitErrorState(Exception e) {
        var state = new ChangeServerFragmentUiState.Builder()
                .isUiEnabled(true)
                .errorMessage(e.getMessage())
                .build();

        uiState.postValue(state);
    }

    private void emitErrorState(ChangeServerFragmentUiState state) {
        uiState.postValue(state);
    }

    private void disableUi() {
        uiState.postValue(new ChangeServerFragmentUiState.Builder()
                .isUiEnabled(false)
                .build());
    }

    public LiveData<ChangeServerFragmentUiState> getUiState() {
        return uiState;
    }

    public void changeManagementServerAddress(String managementServerAddress) {
        disableUi();

        if (isUrlInvalid(managementServerAddress)) {
            emitErrorState(new ChangeServerFragmentUiState.Builder()
                    .isUrlInvalid(true)
                    .isUiEnabled(true)
                    .build());

            return;
        }

        Optional<AuthClient> authenticator = getAuthenticator(managementServerAddress);
        Optional<EnvironmentVariables> environmentVariables = getEnvironmentVariables();
        if (authenticator.isEmpty() || environmentVariables.isEmpty()) {
            return;
        }

        authenticator.get().saveConfigIfSSOSupportedWithEnv(new SSOListener() {
            @Override
            public void onError(Exception e) {
                emitErrorState(e);
            }

            @Override
            public void onSuccess(boolean isSSOEnabled) {
                stopEngineCommand.execute();
                emitSuccessState();
            }
        }, environmentVariables.get().envList);
    }

    public void loginWithSetupKey(String managementServerAddress, String setupKey) {
        disableUi();

        boolean isUrlInvalid = isUrlInvalid(managementServerAddress);
        boolean isSetupKeyInvalid = isSetupKeyInvalid(setupKey);

        if (isUrlInvalid || isSetupKeyInvalid) {
            emitErrorState(new ChangeServerFragmentUiState.Builder()
                    .isUrlInvalid(isUrlInvalid)
                    .isSetupKeyInvalid(isSetupKeyInvalid)
                    .isUiEnabled(true)
                    .build());

            return;
        }

        Optional<AuthClient> authenticator = getAuthenticator(managementServerAddress);
        Optional<EnvironmentVariables> environmentVariables = getEnvironmentVariables();
        if (authenticator.isEmpty() || environmentVariables.isEmpty()) {
            return;
        }

        authenticator.get().loginWithSetupKeyAndSaveConfigWithEnv(new ErrListener() {
            @Override
            public void onError(Exception e) {
                emitErrorState(e);
            }

            @Override
            public void onSuccess() {
                stopEngineCommand.execute();
                emitSuccessState();
            }
        }, setupKey, deviceName, environmentVariables.get().envList);
    }
}
