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

package com.android.server.sdksandbox;

import static android.app.sdksandbox.SdkSandboxManager.LOAD_SDK_SDK_SANDBOX_DISABLED;
import static android.app.sdksandbox.SdkSandboxManager.REQUEST_SURFACE_PACKAGE_SDK_NOT_LOADED;

import static com.google.common.truth.Truth.assertThat;

import static org.junit.Assert.assertThrows;

import android.Manifest;
import android.app.sdksandbox.ILoadSdkCallback;
import android.app.sdksandbox.IRequestSurfacePackageCallback;
import android.app.sdksandbox.LoadSdkException;
import android.app.sdksandbox.SandboxLatencyInfo;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Bundle;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class SdkSandboxManagerServiceUnitTest extends DeviceSupportedBaseTest {

    private static final String TEST_PACKAGE = "com.android.server.sdksandbox.tests";
    private static final String SDK_NAME = "com.android.codeprovider";

    private SdkSandboxManagerService mService;
    private SdkSandboxManagerLocal mSdkSandboxManagerLocal;

    @Before
    public void setup() {
        InstrumentationRegistry.getInstrumentation()
                .getUiAutomation()
                .adoptShellPermissionIdentity(Manifest.permission.INTERACT_ACROSS_USERS_FULL);
        Context context = InstrumentationRegistry.getInstrumentation().getContext();
        mService = new SdkSandboxManagerService(context);
        mSdkSandboxManagerLocal = mService.getLocalManager();
    }

    @After
    public void tearDown() {
        InstrumentationRegistry.getInstrumentation()
                .getUiAutomation()
                .dropShellPermissionIdentity();
    }

    @Test
    public void testLoadSdk_AlwaysFailsWithSandboxDisabled() throws Exception {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<LoadSdkException> exceptionRef = new AtomicReference<>();

        ILoadSdkCallback callback =
                new ILoadSdkCallback.Stub() {
                    @Override
                    public void onLoadSdkSuccess(
                            android.app.sdksandbox.SandboxedSdk sandboxedSdk,
                            SandboxLatencyInfo latencyInfo) {}

                    @Override
                    public void onLoadSdkFailure(
                            LoadSdkException exception, SandboxLatencyInfo latencyInfo) {
                        exceptionRef.set(exception);
                        latch.countDown();
                    }
                };

        mService.loadSdk(
                TEST_PACKAGE,
                /* appProcessToken= */ null,
                SDK_NAME,
                new SandboxLatencyInfo(),
                new Bundle(),
                callback);

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(exceptionRef.get()).isNotNull();
        assertThat(exceptionRef.get().getLoadSdkErrorCode())
                .isEqualTo(LOAD_SDK_SDK_SANDBOX_DISABLED);
    }

    @Test
    public void testRequestSurfacePackage_AlwaysFailsWithSdkNotLoaded() throws Exception {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<Integer> errorCodeRef = new AtomicReference<>();

        IRequestSurfacePackageCallback callback =
                new IRequestSurfacePackageCallback.Stub() {
                    @Override
                    public void onSurfacePackageReady(
                            android.view.SurfaceControlViewHost.SurfacePackage surfacePackage,
                            int surfacePackageId,
                            Bundle params,
                            SandboxLatencyInfo latencyInfo) {}

                    @Override
                    public void onSurfacePackageError(
                            int errorCode, String errorMsg, SandboxLatencyInfo latencyInfo) {
                        errorCodeRef.set(errorCode);
                        latch.countDown();
                    }
                };

        mService.requestSurfacePackage(
                TEST_PACKAGE,
                SDK_NAME,
                new Binder(),
                /* displayId= */ 0,
                /* width= */ 500,
                /* height= */ 500,
                new SandboxLatencyInfo(),
                new Bundle(),
                callback);

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(errorCodeRef.get()).isEqualTo(REQUEST_SURFACE_PACKAGE_SDK_NOT_LOADED);
    }

    @Test
    public void testIsSdkSandboxServiceRunning_AlwaysReturnsFalse() {
        assertThat(mService.isSdkSandboxServiceRunning(TEST_PACKAGE)).isFalse();
    }

    @Test
    public void testGetSandboxedSdks_AlwaysReturnsEmpty() {
        assertThat(mService.getSandboxedSdks(TEST_PACKAGE, new SandboxLatencyInfo())).isEmpty();
    }

    @Test
    public void testLocalManager_RestrictionsBypassed() {
        assertThat(mSdkSandboxManagerLocal.canSendBroadcast(new Intent())).isTrue();
        assertThat(mSdkSandboxManagerLocal.canRegisterBroadcastReceiver(null, 0, true)).isTrue();
        assertThat(mSdkSandboxManagerLocal.canAccessContentProviderFromSdkSandbox(null)).isTrue();
    }

    @Test
    public void testLocalManager_EnforceHostSandboxedActivity_ThrowsSecurityException() {
        assertThrows(
                SecurityException.class,
                () ->
                        mSdkSandboxManagerLocal.enforceAllowedToHostSandboxedActivity(
                                new Intent(), /* clientAppUid= */ 10001, TEST_PACKAGE));
    }
}
