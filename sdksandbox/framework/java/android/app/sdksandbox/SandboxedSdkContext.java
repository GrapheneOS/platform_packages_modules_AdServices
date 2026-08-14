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

package android.app.sdksandbox;

import android.annotation.Hide;
import android.annotation.NonNull;
import android.annotation.Nullable;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;

/**
 * Refers to the context of the SDK loaded in the SDK sandbox process.
 *
 * @deprecated The SDK sandbox is no longer supported.
 */
@Deprecated
@Hide
public final class SandboxedSdkContext extends ContextWrapper {

    private final String mClientPackageName;
    private final String mSdkPackageName;
    private final String mSdkName;

    @Hide
    public SandboxedSdkContext(
            @NonNull Context baseContext,
            @NonNull ClassLoader classLoader,
            @NonNull String clientPackageName,
            @NonNull ApplicationInfo clientAppInfo,
            @NonNull String sdkName,
            @Nullable String sdkCeDataDir,
            @Nullable String sdkDeDataDir) {
        super(baseContext);
        mClientPackageName = clientPackageName;
        mSdkPackageName = (clientAppInfo != null) ? clientAppInfo.packageName : "";
        mSdkName = sdkName;
    }

    /** Get the package name of the client app. */
    @NonNull
    public String getClientPackageName() {
        return mClientPackageName;
    }

    /** Get the package name of the SDK. */
    @NonNull
    public String getSdkPackageName() {
        return mSdkPackageName;
    }

    /** Get the name of the SDK. */
    @NonNull
    public String getSdkName() {
        return mSdkName;
    }
}
