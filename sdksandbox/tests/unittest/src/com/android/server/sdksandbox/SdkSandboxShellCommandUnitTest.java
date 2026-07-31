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

import static com.android.server.sdksandbox.SdkSandboxShellCommand.ADSERVICES_CMD;

import static com.google.common.truth.Truth.assertThat;

import android.content.Context;
import android.os.Binder;
import android.os.Process;
import android.os.UserHandle;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.io.FileDescriptor;

public class SdkSandboxShellCommandUnitTest extends DeviceSupportedBaseTest {
    private static final String DEBUGGABLE_PACKAGE = "android.app.debuggable";
    private Context mSpyContext;
    private SdkSandboxManagerService mService;

    private final FileDescriptor mIn = FileDescriptor.in;
    private final FileDescriptor mOut = FileDescriptor.out;
    private final FileDescriptor mErr = FileDescriptor.err;

    private Binder mAdServicesBinder;

    @Before
    public void setup() throws Exception {
        mAdServicesBinder = Mockito.mock(Binder.class);
        mSpyContext = Mockito.spy(InstrumentationRegistry.getInstrumentation().getContext());
        mService = Mockito.spy(new SdkSandboxManagerService(mSpyContext));
        Mockito.doReturn(mAdServicesBinder).when(mService).getAdServicesManager();
    }

    @Test
    public void testCommandFailsIfCallerNotShellOrRoot() {
        final SdkSandboxShellCommand.Injector injector =
                new SdkSandboxShellCommand.Injector() {
                    @Override
                    int getCallingUid() {
                        return UserHandle.USER_ALL;
                    }
                };
        final SdkSandboxShellCommand cmd =
                new SdkSandboxShellCommand(mService, mSpyContext, injector);

        assertThat(cmd.exec(mService, mIn, mOut, mErr, new String[] {"start", DEBUGGABLE_PACKAGE}))
                .isEqualTo(-1);
    }

    @Test
    public void testStartAlwaysFailsWithSandboxDisabled() {
        final SdkSandboxShellCommand cmd =
                new SdkSandboxShellCommand(mService, mSpyContext, new ShellInjector());

        assertThat(cmd.exec(mService, mIn, mOut, mErr, new String[] {"start", DEBUGGABLE_PACKAGE}))
                .isEqualTo(-1);
    }

    @Test
    public void testStopAlwaysFailsWithSandboxDisabled() {
        final SdkSandboxShellCommand cmd =
                new SdkSandboxShellCommand(mService, mSpyContext, new ShellInjector());

        assertThat(cmd.exec(mService, mIn, mOut, mErr, new String[] {"stop", DEBUGGABLE_PACKAGE}))
                .isEqualTo(-1);
    }

    @Test
    public void testSetStateAlwaysFailsWithSandboxDisabled() {
        final SdkSandboxShellCommand cmd =
                new SdkSandboxShellCommand(mService, mSpyContext, new ShellInjector());

        assertThat(cmd.exec(mService, mIn, mOut, mErr, new String[] {"set-state", "--enabled"}))
                .isEqualTo(-1);
    }

    @Test
    public void testRunAdServicesShellCommand_supportsAdServicesShellCmd() throws Exception {
        String[] args = new String[] {ADSERVICES_CMD, "echo", "hello"};
        String[] realArgs = new String[] {"echo", "hello"};
        Mockito.when(
                        mAdServicesBinder.handleShellCommand(
                                Mockito.any(), Mockito.any(), Mockito.any(), Mockito.eq(realArgs)))
                .thenReturn(1);
        SdkSandboxShellCommand cmd =
                new SdkSandboxShellCommand(
                        mService,
                        mSpyContext,
                        /* supportsAdServicesShellCmd= */ true,
                        new ShellInjector());

        assertThat(cmd.exec(mService, mIn, mOut, mErr, args)).isEqualTo(1);
    }

    private static class ShellInjector extends SdkSandboxShellCommand.Injector {
        @Override
        int getCallingUid() {
            return Process.SHELL_UID;
        }
    }
}
