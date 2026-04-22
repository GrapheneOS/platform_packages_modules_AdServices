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

import static org.junit.Assert.assertNotNull;

import android.content.Intent;
import android.os.IBinder;

import androidx.test.core.app.ApplicationProvider;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;
import com.android.adservices.service.stats.AdServicesLoggerImpl;
import com.android.modules.utils.testing.ExtendedMockitoRule.SpyStatic;

import org.junit.Test;

/** Unit test for {@link com.android.adservices.topics.TopicsService}. */
@SpyStatic(AdServicesLoggerImpl.class)
public final class TopicsServiceTest extends AdServicesExtendedMockitoTestCase {

    @Test
    public void testBindableTopicsService_noKillswitch() {
        TopicsService topicsService = new TopicsService();
        topicsService.onCreate();

        IBinder binder =
                topicsService.onBind(
                        new Intent(
                                ApplicationProvider.getApplicationContext(), TopicsService.class));

        assertNotNull(binder);
    }
}
