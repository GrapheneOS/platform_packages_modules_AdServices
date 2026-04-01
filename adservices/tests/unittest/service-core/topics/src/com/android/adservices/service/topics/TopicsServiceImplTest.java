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

package com.android.adservices.service.topics;

import static android.adservices.common.AdServicesStatusUtils.STATUS_ADSERVICES_DISABLED;

import static com.android.adservices.common.logging.annotations.ExpectErrorLogUtilWithExceptionCall.Any;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__GET_TOPICS;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__TOPICS;
import static com.android.dx.mockito.inline.extended.ExtendedMockito.doThrow;

import static org.mockito.ArgumentMatchers.any;

import android.adservices.common.CallerMetadata;
import android.adservices.topics.GetTopicsParam;
import android.adservices.topics.GetTopicsResult;
import android.adservices.topics.IGetTopicsCallback;
import android.os.RemoteException;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;
import com.android.adservices.common.logging.annotations.ExpectErrorLogUtilWithExceptionCall;
import com.android.adservices.common.logging.annotations.SetErrorLogUtilDefaultParams;
import com.android.adservices.service.FlagsFactory;
import com.android.adservices.service.stats.AdServicesLogger;
import com.android.adservices.service.stats.AdServicesLoggerImpl;
import com.android.adservices.service.stats.ApiCallStats;
import com.android.adservices.shared.testing.IntFailureSyncCallback;
import com.android.adservices.shared.testing.concurrency.ResultSyncCallback;
import com.android.modules.utils.testing.ExtendedMockitoRule.SpyStatic;

import org.junit.Test;
import org.mockito.Mock;
import org.mockito.Mockito;

/** Unit test for {@link com.android.adservices.service.topics.TopicsServiceImpl}. */
@SpyStatic(FlagsFactory.class)
@SetErrorLogUtilDefaultParams(
        throwable = Any.class,
        ppapiName = AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__TOPICS)
public final class TopicsServiceImplTest extends AdServicesExtendedMockitoTestCase {
    private static final String TEST_APP_PACKAGE_NAME =
            "com.android.adservices.servicecore.topics.unittest";
    private static final String SOME_SDK_NAME = "SomeSdkName";
    private static final int BINDER_CONNECTION_TIMEOUT_MS = 10_000;
    private static final String SDK_PACKAGE_NAME = "test_package_name";
    private static final CallerMetadata CALLER_METADATA =
            new CallerMetadata.Builder().setBinderElapsedTimestamp(100L).build();
    private static final GetTopicsParam REQUEST =
            new GetTopicsParam.Builder()
                    .setAppPackageName(TEST_APP_PACKAGE_NAME)
                    .setSdkName(SOME_SDK_NAME)
                    .setSdkPackageName(SDK_PACKAGE_NAME)
                    .build();
    private final AdServicesLogger mAdServicesLogger =
            Mockito.spy(AdServicesLoggerImpl.getInstance());

    private TopicsServiceImpl mTopicsServiceImpl;

    @Mock private IGetTopicsCallback mMockGetTopicsCallback;

    @Test
    public void getTopics_onResultSucceeded_shouldReturnDisabledStatus() throws Exception {
        mTopicsServiceImpl = new TopicsServiceImpl(mAdServicesLogger);
        ResultSyncCallback<ApiCallStats> logApiCallStatsCallback =
                mocker.mockLogApiCallStats(mAdServicesLogger);
        SyncGetTopicsCallback callback = new SyncGetTopicsCallback();

        mTopicsServiceImpl.getTopics(REQUEST, CALLER_METADATA, callback);

        GetTopicsResult getTopicsResult = callback.assertSuccess();
        expect.withMessage("%s.getResultCode()", getTopicsResult)
                .that(getTopicsResult.getResultCode())
                .isEqualTo(STATUS_ADSERVICES_DISABLED);
        ApiCallStats apiCallStats = logApiCallStatsCallback.assertResultReceived();
        expect.withMessage("%s.getResultCode()", apiCallStats)
                .that(apiCallStats.getResultCode())
                .isEqualTo(STATUS_ADSERVICES_DISABLED);
        expect.withMessage("%s.getAppPackageName()", apiCallStats)
                .that(apiCallStats.getAppPackageName())
                .isEqualTo(TEST_APP_PACKAGE_NAME);
        expect.withMessage("%s.getSdkPackageName()", apiCallStats)
                .that(apiCallStats.getSdkPackageName())
                .isEqualTo(SOME_SDK_NAME);
        expect.withMessage("%s.getApiName()", apiCallStats)
                .that(apiCallStats.getApiName())
                .isEqualTo(AD_SERVICES_API_CALLED__API_NAME__GET_TOPICS);
    }

    @Test
    @ExpectErrorLogUtilWithExceptionCall(
            errorCode = AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR)
    public void getTopics_onResultFailed_shouldLogCel() throws Exception {
        mTopicsServiceImpl = new TopicsServiceImpl(mAdServicesLogger);
        ResultSyncCallback<ApiCallStats> logApiCallStatsCallback =
                mocker.mockLogApiCallStats(mAdServicesLogger);
        doThrow(new RemoteException()).when(mMockGetTopicsCallback).onResult(any());

        mTopicsServiceImpl.getTopics(REQUEST, CALLER_METADATA, mMockGetTopicsCallback);

        ApiCallStats apiCallStats = logApiCallStatsCallback.assertResultReceived();
        expect.withMessage("%s.getResultCode()", apiCallStats)
                .that(apiCallStats.getResultCode())
                .isEqualTo(STATUS_ADSERVICES_DISABLED);
        expect.withMessage("%s.getAppPackageName()", apiCallStats)
                .that(apiCallStats.getAppPackageName())
                .isEqualTo(TEST_APP_PACKAGE_NAME);
        expect.withMessage("%s.getSdkPackageName()", apiCallStats)
                .that(apiCallStats.getSdkPackageName())
                .isEqualTo(SOME_SDK_NAME);
        expect.withMessage("%s.getApiName()", apiCallStats)
                .that(apiCallStats.getApiName())
                .isEqualTo(AD_SERVICES_API_CALLED__API_NAME__GET_TOPICS);
    }

    private static final class SyncGetTopicsCallback extends IntFailureSyncCallback<GetTopicsResult>
            implements IGetTopicsCallback {

        SyncGetTopicsCallback() {
            super(BINDER_CONNECTION_TIMEOUT_MS);
        }
    }
}
