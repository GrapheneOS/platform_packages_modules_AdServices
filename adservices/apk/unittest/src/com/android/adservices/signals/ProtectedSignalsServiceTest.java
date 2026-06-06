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

package com.android.adservices.signals;

import static org.junit.Assert.assertNotNull;

import android.content.Intent;
import android.os.IBinder;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;

import org.junit.Test;

/** Service tests for protected signals */
public final class ProtectedSignalsServiceTest extends AdServicesExtendedMockitoTestCase {

    @Test
    public void testBindableProtectedSignalsService_noKillswitch() {
        ProtectedSignalsService protectedSignalsService = new ProtectedSignalsService();
        protectedSignalsService.onCreate();

        IBinder binder =
                protectedSignalsService.onBind(
                        new Intent(mAppContext, ProtectedSignalsService.class));

        assertNotNull(binder);
    }
}
