/*
 * Copyright (C) 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.app.sdksandbox.sdkprovider;

import static android.app.sdksandbox.SdkSandboxManager.LOAD_SDK_SDK_SANDBOX_DISABLED;
import static android.app.sdksandbox.sdkprovider.SdkSandboxController.SDK_SANDBOX_CONTROLLER_SERVICE;

import android.annotation.CallbackExecutor;
import android.annotation.FlaggedApi;
import android.annotation.Hide;
import android.annotation.NonNull;
import android.annotation.SystemService;
import android.app.sdksandbox.AppOwnedSdkSandboxInterface;
import android.app.sdksandbox.LoadSdkException;
import android.app.sdksandbox.SandboxedSdk;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.OutcomeReceiver;

import androidx.annotation.RequiresApi;

import com.android.modules.utils.build.SdkLevel;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * Controller that is used by SDK loaded in the sandbox to access information provided by the sdk
 * sandbox.
 *
 * @deprecated The SDK sandbox is no longer supported.
 */
@Deprecated
@FlaggedApi(android.app.sdksandbox.flags.Flags.FLAG_SDK_SANDBOX_API_DEPRECATION)
@SystemService(SDK_SANDBOX_CONTROLLER_SERVICE)
public class SdkSandboxController {
    public static final String SDK_SANDBOX_CONTROLLER_SERVICE = "sdk_sandbox_controller_service";

    @Hide
    public static final String CLIENT_SHARED_PREFERENCES_NAME =
            "com.android.sdksandbox.client_sharedpreferences";

    private Context mContext;

    /**
     * Create SdkSandboxController.
     */
    @Hide
    public SdkSandboxController(@NonNull Context context) {
        initialize(context);
    }

    /**
     * Initializes {@link SdkSandboxController} with the given {@code context}.
     */
    @Hide
    public SdkSandboxController initialize(@NonNull Context context) {
        mContext = context;
        return this;
    }

    /** Fetches all {@link AppOwnedSdkSandboxInterface} that are registered by the app. */
    @NonNull
    public List<AppOwnedSdkSandboxInterface> getAppOwnedSdkSandboxInterfaces() {
        return Collections.emptyList();
    }

    /** Fetches information about Sdks that are loaded in the sandbox. */
    @NonNull
    public List<SandboxedSdk> getSandboxedSdks() {
        return Collections.emptyList();
    }

    /** Loads SDK in an SDK sandbox java process. */
    public void loadSdk(
            @NonNull String sdkName,
            @NonNull Bundle params,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<SandboxedSdk, LoadSdkException> receiver) {
        Objects.requireNonNull(sdkName, "sdkName should not be null");
        Objects.requireNonNull(params, "params should not be null");
        Objects.requireNonNull(executor, "executor should not be null");
        Objects.requireNonNull(receiver, "receiver should not be null");

        executor.execute(
                () ->
                        receiver.onError(
                                new LoadSdkException(
                                        LOAD_SDK_SDK_SANDBOX_DISABLED, "SDK sandbox is disabled")));
    }

    /** Returns {@link SharedPreferences} containing data synced from the client app. */
    @NonNull
    public SharedPreferences getClientSharedPreferences() {
        return mContext.getApplicationContext()
                .getSharedPreferences(CLIENT_SHARED_PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Returns an identifier for a {@link SdkSandboxActivityHandler} after registering it.
     */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    @NonNull
    public IBinder registerSdkSandboxActivityHandler(
            @NonNull SdkSandboxActivityHandler sdkSandboxActivityHandler) {
        if (!SdkLevel.isAtLeastU()) {
            throw new UnsupportedOperationException();
        }
        throw new UnsupportedOperationException("SDK sandbox is disabled");
    }

    /** Unregister an already registered {@link SdkSandboxActivityHandler}. */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    @NonNull
    public void unregisterSdkSandboxActivityHandler(
            @NonNull SdkSandboxActivityHandler sdkSandboxActivityHandler) {
        if (!SdkLevel.isAtLeastU()) {
            throw new UnsupportedOperationException();
        }
    }

    /**
     * Returns the package name of the client app.
     */
    @NonNull
    public String getClientPackageName() {
        return mContext.getPackageName();
    }

    /** Registers a listener to be notified of changes in the client's process importance. */
    public void registerSdkSandboxClientImportanceListener(
            @NonNull @CallbackExecutor Executor executor,
            @NonNull SdkSandboxClientImportanceListener listener) {
        Objects.requireNonNull(executor, "executor should not be null");
        Objects.requireNonNull(listener, "listener should not be null");
    }

    /** Unregisters a listener previously registered. */
    public void unregisterSdkSandboxClientImportanceListener(
            @NonNull SdkSandboxClientImportanceListener listener) {
        Objects.requireNonNull(listener, "listener should not be null");
    }

    @Hide
    public static class SdkSandboxClientImportanceListenerProxy {
        private final Executor mExecutor;
        public final SdkSandboxClientImportanceListener listener;

        SdkSandboxClientImportanceListenerProxy(
                Executor executor, SdkSandboxClientImportanceListener listener) {
            mExecutor = executor;
            this.listener = listener;
        }

        @Hide
        public void onForegroundImportanceChanged(boolean isForeground) {
            mExecutor.execute(() -> listener.onForegroundImportanceChanged(isForeground));
        }
    }
}
