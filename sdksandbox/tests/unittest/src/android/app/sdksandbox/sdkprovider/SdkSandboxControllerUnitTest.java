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

import static com.google.common.truth.Truth.assertThat;

import static org.junit.Assert.assertThrows;

import android.app.sdksandbox.LoadSdkException;
import android.app.sdksandbox.SandboxedSdk;
import android.content.Context;
import android.os.Bundle;

import androidx.test.platform.app.InstrumentationRegistry;

import com.android.server.sdksandbox.DeviceSupportedBaseTest;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(JUnit4.class)
public class SdkSandboxControllerUnitTest extends DeviceSupportedBaseTest {

    private Context mContext;
    private SdkSandboxController mController;

    @Before
    public void setup() throws Exception {
        mContext = InstrumentationRegistry.getInstrumentation().getContext();
        mController = new SdkSandboxController(mContext);
    }

    @Test
    public void testCreateInstance() {
        assertThat(mController).isNotNull();
    }

    @Test
    public void testGetAppOwnedSdkSandboxInterfaces_AlwaysReturnsEmpty() {
        assertThat(mController.getAppOwnedSdkSandboxInterfaces()).isEmpty();
    }

    @Test
    public void testGetSandboxedSdks_AlwaysReturnsEmpty() {
        assertThat(mController.getSandboxedSdks()).isEmpty();
    }

    @Test
    public void testLoadSdk_AlwaysFailsWithSandboxDisabled() throws Exception {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<LoadSdkException> exceptionRef = new AtomicReference<>();

        mController.loadSdk(
                "testSdk",
                new Bundle(),
                Runnable::run,
                new android.os.OutcomeReceiver<SandboxedSdk, LoadSdkException>() {
                    @Override
                    public void onResult(SandboxedSdk result) {}

                    @Override
                    public void onError(LoadSdkException error) {
                        exceptionRef.set(error);
                        latch.countDown();
                    }
                });

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(exceptionRef.get()).isNotNull();
        assertThat(exceptionRef.get().getLoadSdkErrorCode())
                .isEqualTo(LOAD_SDK_SDK_SANDBOX_DISABLED);
    }

    @Test
    public void testGetClientSharedPreferences_ReturnsPreferences() {
        assertThat(mController.getClientSharedPreferences()).isNotNull();
    }

    @Test
    public void testGetClientPackageName_ReturnsContextPackage() {
        assertThat(mController.getClientPackageName()).isEqualTo(mContext.getPackageName());
    }

    @Test
    public void testRegisterSdkSandboxActivityHandler_ThrowsUnsupportedOperationException() {
        assertThrows(
                UnsupportedOperationException.class,
                () -> mController.registerSdkSandboxActivityHandler(activity -> {}));
    }
}
