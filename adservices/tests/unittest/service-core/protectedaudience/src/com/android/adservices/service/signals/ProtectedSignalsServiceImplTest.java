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

package com.android.adservices.service.signals;


import static com.android.adservices.common.logging.annotations.ExpectErrorLogUtilWithExceptionCall.Any;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__UPDATE_SIGNALS;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__PAS;
import static com.android.dx.mockito.inline.extended.ExtendedMockito.doThrow;
import static com.android.dx.mockito.inline.extended.ExtendedMockito.verify;

import static com.google.common.truth.Truth.assertWithMessage;

import static org.mockito.ArgumentMatchers.any;

import android.adservices.common.AdServicesStatusUtils;
import android.adservices.common.CommonFixture;
import android.adservices.common.FledgeErrorResponse;
import android.adservices.signals.UpdateSignalsCallback;
import android.adservices.signals.UpdateSignalsInput;
import android.net.Uri;
import android.os.RemoteException;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;
import com.android.adservices.common.logging.annotations.ExpectErrorLogUtilWithExceptionCall;
import com.android.adservices.common.logging.annotations.SetErrorLogUtilDefaultParams;
import com.android.adservices.service.signals.SignalsFixture.UpdateSignalsSyncCallback;
import com.android.adservices.service.stats.AdServicesLogger;
import com.android.adservices.shared.testing.annotations.RequiresSdkLevelAtLeastT;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;

@RequiresSdkLevelAtLeastT(reason = "Protected App Signals is enabled for T+")
@SetErrorLogUtilDefaultParams(
        throwable = Any.class,
        ppapiName = AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__PAS)
public final class ProtectedSignalsServiceImplTest extends AdServicesExtendedMockitoTestCase {

    private static final Uri URI = Uri.parse("https://example.com");
    private static final String PACKAGE = CommonFixture.TEST_PACKAGE_NAME_1;

    @Mock private AdServicesLogger mAdServicesLoggerMock;
    @Mock private UpdateSignalsCallback mMockUpdateSignalsCallback;

    private final UpdateSignalsInput mInput = new UpdateSignalsInput.Builder(URI, PACKAGE).build();

    private ProtectedSignalsServiceImpl mProtectedSignalsService;
    private UpdateSignalsSyncCallback mUpdateSignalsCallback;

    @Before
    public void setup() {
        mUpdateSignalsCallback = new UpdateSignalsSyncCallback();
        mProtectedSignalsService = new ProtectedSignalsServiceImpl(mAdServicesLoggerMock);
    }

    @Test
    public void testUpdateSignals_succeeded_shouldReturnDisabledStatus() throws Exception {
        mProtectedSignalsService.updateSignals(mInput, mUpdateSignalsCallback);

        FledgeErrorResponse error = mUpdateSignalsCallback.assertFailureReceived();
        assertWithMessage("Verifies deprecation status code.")
                .that(error.getStatusCode())
                .isEqualTo(AdServicesStatusUtils.STATUS_ADSERVICES_DISABLED);
        verify(mAdServicesLoggerMock)
                .logFledgeApiCallStats(
                        AD_SERVICES_API_CALLED__API_NAME__UPDATE_SIGNALS,
                        PACKAGE,
                        AdServicesStatusUtils.STATUS_ADSERVICES_DISABLED, /* latencyMs */
                        0);
    }

    @Test
    @ExpectErrorLogUtilWithExceptionCall(
            errorCode = AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR)
    public void testUpdateSignals_shouldLogCel() throws Exception {
        doThrow(new RemoteException()).when(mMockUpdateSignalsCallback).onFailure(any());

        mProtectedSignalsService.updateSignals(mInput, mMockUpdateSignalsCallback);

        verify(mAdServicesLoggerMock)
                .logFledgeApiCallStats(
                        AD_SERVICES_API_CALLED__API_NAME__UPDATE_SIGNALS,
                        PACKAGE,
                        AdServicesStatusUtils.STATUS_ADSERVICES_DISABLED, /* latencyMs */
                        0);
    }
}
