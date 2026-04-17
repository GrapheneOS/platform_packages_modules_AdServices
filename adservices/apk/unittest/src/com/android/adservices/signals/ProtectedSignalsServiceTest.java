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

import static com.android.adservices.service.FlagsConstants.KEY_PROTECTED_SIGNALS_ENABLED;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.content.Intent;
import android.os.IBinder;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;

import org.junit.Test;

/** Service tests for protected signals */
public final class ProtectedSignalsServiceTest extends AdServicesExtendedMockitoTestCase {

    /** Tests that the service is not bindable when the feature flag is disabled. */
    @Test
    public void testBindableProtectedSignalsService_killswitchOn() {
        flags.setFlag(KEY_PROTECTED_SIGNALS_ENABLED, false);
        ProtectedSignalsService protectedSignalsService = new ProtectedSignalsService(mFakeFlags);
        protectedSignalsService.onCreate();
        IBinder binder = protectedSignalsService.onBind(getIntentForProtectedSignalsService());
        assertNull(binder);
    }

    /** Tests that the service is bindable when the feature flag is enabled. */
    @Test
    public void testBindableProtectedSignalsService_killswitchOff() {
        flags.setFlag(KEY_PROTECTED_SIGNALS_ENABLED, true);
        ProtectedSignalsService protectedSignalsService = new ProtectedSignalsService(mFakeFlags);
        protectedSignalsService.onCreate();
        IBinder binder = protectedSignalsService.onBind(getIntentForProtectedSignalsService());
        assertNotNull(binder);
    }

    private Intent getIntentForProtectedSignalsService() {
        return new Intent(mAppContext, ProtectedSignalsService.class);
    }
}
