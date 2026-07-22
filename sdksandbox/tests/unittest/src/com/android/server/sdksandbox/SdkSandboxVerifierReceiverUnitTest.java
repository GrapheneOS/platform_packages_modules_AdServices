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

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;
import org.mockito.Mockito;

import java.io.File;

/** Unit tests for {@link SdkSandboxVerifierReceiver}. */
@RunWith(JUnit4.class)
public class SdkSandboxVerifierReceiverUnitTest extends DeviceSupportedBaseTest {

    private static final Intent VERIFY_INTENT =
            new Intent()
                    .setData(Uri.fromFile(new File("sdk.apk")))
                    .putExtra(PackageManager.EXTRA_VERIFICATION_ID, 123);

    private SdkSandboxVerifierReceiver mVerifierReceiver;
    private Context mSpyContext;
    private PackageManager mSpyPm;

    @Before
    public void setup() {
        InstrumentationRegistry.getInstrumentation()
                .getUiAutomation()
                .adoptShellPermissionIdentity(
                        Manifest.permission.READ_DEVICE_CONFIG,
                        Manifest.permission.PACKAGE_VERIFICATION_AGENT);

        mVerifierReceiver = new SdkSandboxVerifierReceiver();
        Context context = InstrumentationRegistry.getInstrumentation().getContext();
        mSpyContext = Mockito.spy(context);

        mSpyPm = Mockito.spy(mSpyContext.getPackageManager());

        Mockito.when(mSpyContext.getPackageManager()).thenReturn(mSpyPm);
    }

    @Test
    public void verifierBroadcastReceived_alwaysAllowsInstallation() {
        mVerifierReceiver.verifySdkHandler(mSpyContext, VERIFY_INTENT);

        Mockito.verify(mSpyPm).verifyPendingInstall(123, PackageManager.VERIFICATION_ALLOW);
    }
}
