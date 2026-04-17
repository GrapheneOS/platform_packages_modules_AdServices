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

package com.android.adservices.customaudience;

import static com.android.adservices.service.FlagsConstants.KEY_FLEDGE_CUSTOM_AUDIENCE_SERVICE_KILL_SWITCH;
import static com.android.dx.mockito.inline.extended.ExtendedMockito.any;
import static com.android.dx.mockito.inline.extended.ExtendedMockito.doReturn;
import static com.android.dx.mockito.inline.extended.ExtendedMockito.spyOn;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.IBinder;

import androidx.test.core.app.ApplicationProvider;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;
import com.android.adservices.service.customaudience.CustomAudienceServiceImpl;
import com.android.modules.utils.testing.ExtendedMockitoRule.SpyStatic;

import org.junit.Test;
import org.mockito.Mock;

@SpyStatic(CustomAudienceServiceImpl.class)
public final class CustomAudienceServiceTest extends AdServicesExtendedMockitoTestCase {

    @Mock private PackageManager mPackageManagerMock;
    @Mock private CustomAudienceServiceImpl mMockCustomAudienceServiceImpl;

    /** Tests that the service is not bindable when the feature flag is disabled. */
    @Test
    public void testBindableCustomAudienceServiceKillSwitchOn() {
        flags.setFlag(KEY_FLEDGE_CUSTOM_AUDIENCE_SERVICE_KILL_SWITCH, true);
        CustomAudienceService customAudienceService = new CustomAudienceService(mFakeFlags);

        customAudienceService.onCreate();
        IBinder binder = customAudienceService.onBind(getIntentForCustomAudienceService());

        assertNull(binder);
    }

    /** Tests that the service is bindable when the feature flag is enabled. */
    @Test
    public void testBindableCustomAudienceServiceKillSwitchOff() {
        doReturn(mMockCustomAudienceServiceImpl)
                .when(() -> CustomAudienceServiceImpl.create(any(Context.class)));
        flags.setFlag(KEY_FLEDGE_CUSTOM_AUDIENCE_SERVICE_KILL_SWITCH, false);
        CustomAudienceService customAudienceServiceSpy = new CustomAudienceService(mFakeFlags);
        spyOn(customAudienceServiceSpy);
        doReturn(mPackageManagerMock).when(customAudienceServiceSpy).getPackageManager();

        customAudienceServiceSpy.onCreate();
        IBinder binder = customAudienceServiceSpy.onBind(getIntentForCustomAudienceService());

        assertNotNull(binder);
    }

    private Intent getIntentForCustomAudienceService() {
        return new Intent(ApplicationProvider.getApplicationContext(), CustomAudienceService.class);
    }


}
