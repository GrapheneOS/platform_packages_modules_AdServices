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

package com.android.adservices.topics;

import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__ERROR_CODE__TOPICS_API_DISABLED;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__TOPICS;
import static com.android.dx.mockito.inline.extended.ExtendedMockito.doReturn;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.content.Intent;
import android.os.IBinder;

import androidx.test.core.app.ApplicationProvider;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;
import com.android.adservices.common.logging.annotations.ExpectErrorLogUtilCall;
import com.android.adservices.service.FlagsFactory;
import com.android.adservices.service.stats.AdServicesLoggerImpl;
import com.android.modules.utils.testing.ExtendedMockitoRule.SpyStatic;

import org.junit.Test;

/** Unit test for {@link com.android.adservices.topics.TopicsService}. */
@SpyStatic(FlagsFactory.class)
@SpyStatic(AdServicesLoggerImpl.class)
public final class TopicsServiceTest extends AdServicesExtendedMockitoTestCase {

    @Test
    public void testBindableTopicsService_killswitchOff() {
        // Killswitch is off.
        doReturn(false).when(mMockFlags).getTopicsKillSwitch();
        mocker.mockGetFlags(mMockFlags);

        TopicsService topicsService = new TopicsService();
        topicsService.onCreate();
        IBinder binder = topicsService.onBind(getIntentForTopicsService());

        assertNotNull(binder);
    }

    @Test
    @ExpectErrorLogUtilCall(
            errorCode = AD_SERVICES_ERROR_REPORTED__ERROR_CODE__TOPICS_API_DISABLED,
            ppapiName = AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__TOPICS,
            times = 2)
    public void testBindableTopicsService_killswitchOn() {
        // Killswitch is on.
        doReturn(true).when(mMockFlags).getTopicsKillSwitch();
        mocker.mockGetFlags(mMockFlags);

        TopicsService topicsService = new TopicsService();
        topicsService.onCreate();
        IBinder binder = topicsService.onBind(getIntentForTopicsService());

        assertNull(binder);
    }

    private Intent getIntentForTopicsService() {
        return new Intent(ApplicationProvider.getApplicationContext(), TopicsService.class);
    }
}
