/*
 * Copyright (C) 2023 The Android Open Source Project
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

package com.android.server.sdksandbox;

import android.content.Context;
import android.os.SystemClock;

import java.util.ArrayDeque;
import java.util.List;

public class FakeInjector extends SdkSandboxManagerService.Injector {
    private SdkSandboxStorageManager mSdkSandboxStorageManager = null;
    private ArrayDeque<Long> mLatencyTimeSeries = new ArrayDeque<>();

    public FakeInjector(Context context) {
        super(context);
    }

    public FakeInjector(Context context, SdkSandboxStorageManager sdkSandboxStorageManager) {
        super(context);
        mSdkSandboxStorageManager = sdkSandboxStorageManager;
    }

    @Override
    public SdkSandboxStorageManager getSdkSandboxStorageManager() {
        if (mSdkSandboxStorageManager != null) {
            return mSdkSandboxStorageManager;
        }
        return super.getSdkSandboxStorageManager();
    }

    @Override
    public long elapsedRealtime() {
        if (mLatencyTimeSeries.isEmpty()) {
            return SystemClock.elapsedRealtime();
        }

        return mLatencyTimeSeries.poll();
    }

    void setLatencyTimeSeries(List<Long> latencyTimeSeries) {
        mLatencyTimeSeries = new ArrayDeque<>(latencyTimeSeries);
    }

    void resetTimeSeries() {
        mLatencyTimeSeries.clear();
    }
}
