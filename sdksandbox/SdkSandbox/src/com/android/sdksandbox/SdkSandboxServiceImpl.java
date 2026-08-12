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

package com.android.sdksandbox;

import static android.app.sdksandbox.SdkSandboxManager.LOAD_SDK_SDK_SANDBOX_DISABLED;

import android.annotation.NonNull;
import android.app.Service;
import android.app.sdksandbox.ISdkToServiceCallback;
import android.app.sdksandbox.LoadSdkException;
import android.app.sdksandbox.SandboxLatencyInfo;
import android.app.sdksandbox.SharedPreferencesUpdate;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;

import java.util.List;

/** Implementation of Sdk Sandbox Service. */
public class SdkSandboxServiceImpl extends Service {

    private ISdkSandboxService.Stub mBinder;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    @Override
    public void onCreate() {
        mBinder = new SdkSandboxServiceDelegate();
    }

    final class SdkSandboxServiceDelegate extends ISdkSandboxService.Stub {
        @Override
        public void initialize(@NonNull ISdkToServiceCallback sdkToServiceCallback) {}

        @Override
        public void computeSdkStorage(
                @NonNull List<String> sharedPaths,
                @NonNull List<String> sdkPaths,
                @NonNull IComputeSdkStorageCallback callback) {
            try {
                callback.onStorageInfoComputed(0, 0);
            } catch (RemoteException e) {
                // ignore
            }
        }

        @Override
        public void loadSdk(
                @NonNull String callingPackageName,
                @NonNull ApplicationInfo applicationInfo,
                @NonNull String sdkName,
                @NonNull String sdkProviderClassName,
                @NonNull ApplicationInfo customizedApplicationInfo,
                @NonNull Bundle params,
                @NonNull ILoadSdkInSandboxCallback callback,
                @NonNull SandboxLatencyInfo sandboxLatencyInfo) {
            try {
                callback.onLoadSdkError(
                        new LoadSdkException(
                                LOAD_SDK_SDK_SANDBOX_DISABLED, "SDK sandbox is disabled"),
                        sandboxLatencyInfo);
            } catch (RemoteException e) {
                // ignore
            }
        }

        @Override
        public void unloadSdk(
                @NonNull String sdkName,
                @NonNull IUnloadSdkInSandboxCallback callback,
                @NonNull SandboxLatencyInfo sandboxLatencyInfo) {
            try {
                callback.onUnloadSdk(sandboxLatencyInfo);
            } catch (RemoteException e) {
                // ignore
            }
        }

        @Override
        public void syncDataFromClient(@NonNull SharedPreferencesUpdate update) {}

        @Override
        public void notifySdkSandboxClientImportanceChange(boolean isForeground) {}
    }
}
