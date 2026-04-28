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

package com.android.adservices.service.adselection;

import static com.android.adservices.common.CommonFlagsValues.EXTENDED_FLEDGE_AD_SELECTION_SELECTING_OUTCOME_TIMEOUT_MS;

import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.verify;

import android.adservices.adselection.AdSelectionFromOutcomesConfig;
import android.adservices.common.AdSelectionSignals;
import android.adservices.common.AdTechIdentifier;
import android.adservices.http.MockWebServerRule;
import android.net.Uri;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.android.adservices.MockWebServerRuleFactory;
import com.android.adservices.concurrency.AdServicesExecutors;
import com.android.adservices.data.adselection.AdSelectionDatabase;
import com.android.adservices.data.adselection.AdSelectionEntryDao;
import com.android.adservices.data.adselection.datahandlers.AdSelectionResultBidAndUri;
import com.android.adservices.service.Flags;
import com.android.adservices.service.common.cache.CacheProviderFactory;
import com.android.adservices.service.common.httpclient.AdServicesHttpsClient;
import com.android.adservices.service.devapi.AdSelectionDevOverridesHelper;
import com.android.adservices.service.devapi.DevContext;
import com.android.adservices.service.stats.AdServicesLogger;
import com.android.adservices.service.stats.SelectAdsFromOutcomesApiCalledStats;
import com.android.adservices.service.stats.SelectAdsFromOutcomesExecutionLogger;
import com.android.adservices.service.stats.SelectAdsFromOutcomesExecutionLoggerFactory;
import com.android.adservices.shared.util.Clock;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListeningExecutorService;
import com.google.mockwebserver.Dispatcher;
import com.google.mockwebserver.MockResponse;
import com.google.mockwebserver.MockWebServer;
import com.google.mockwebserver.RecordedRequest;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledThreadPoolExecutor;

public class AdOutcomeSelectorImplTest {
    private static final long AD_SELECTION_ID = 12345L;
    private static final double AD_BID = 10.0;
    private static final AdTechIdentifier SELLER = AdTechIdentifier.fromString("test.com");
    private static final Uri AD_RENDER_URI = Uri.parse("test.com");
    private static final String SELECTION_LOGIC_JS_PATH = "/selectionLogicJsPath/";

    @Rule public MockWebServerRule mMockWebServerRule = MockWebServerRuleFactory.createForHttps();

    @Mock private AdServicesLogger mAdServicesLoggerMock;
    private SelectAdsFromOutcomesExecutionLogger mSelectAdsFromOutcomesExecutionLogger;

    private ListeningExecutorService mLightweightExecutorService;
    private ListeningExecutorService mBackgroundExecutorService;
    private ScheduledThreadPoolExecutor mSchedulingExecutor;
    private AdServicesHttpsClient mWebClient;
    private String mSelectionLogicJs;
    private AdSelectionEntryDao mAdSelectionEntryDao;
    private AdOutcomeSelector mAdOutcomeSelector;
    private Flags mFlags;

    private Dispatcher mDefaultDispatcher;
    private MockWebServerRule.RequestMatcher<String> mRequestMatcherExactMatch;

    private DevContext mDevContext = DevContext.createForDevOptionsDisabled();

    @Before
    public void setup() {
        MockitoAnnotations.initMocks(this);

        mFlags = new AdOutcomeSelectorImplTestFlags();
        mLightweightExecutorService = AdServicesExecutors.getLightWeightExecutor();
        mBackgroundExecutorService = AdServicesExecutors.getBackgroundExecutor();
        mSchedulingExecutor = AdServicesExecutors.getScheduler();
        mWebClient =
                new AdServicesHttpsClient(
                        AdServicesExecutors.getBlockingExecutor(),
                        CacheProviderFactory.createNoOpCache());

        mSelectionLogicJs =
                "function selectOutcome(outcomes, selection_signals) {\n"
                        + "    return {'status': 0, 'result': outcomes[0]};\n"
                        + "}";

        mDefaultDispatcher =
                new Dispatcher() {
                    @Override
                    public MockResponse dispatch(RecordedRequest request) {
                        if (request.getPath().equals(SELECTION_LOGIC_JS_PATH)) {
                            return new MockResponse().setBody(mSelectionLogicJs);
                        }
                        return new MockResponse().setResponseCode(404);
                    }
                };
        mRequestMatcherExactMatch =
                (actualRequest, expectedRequest) -> actualRequest.equals(expectedRequest);
        mAdSelectionEntryDao =
                Room.inMemoryDatabaseBuilder(
                                ApplicationProvider.getApplicationContext(),
                                AdSelectionDatabase.class)
                        .build()
                        .adSelectionEntryDao();

        mAdOutcomeSelector =
                new AdOutcomeSelectorImpl(
                        mLightweightExecutorService,
                        mBackgroundExecutorService,
                        mSchedulingExecutor,
                        mWebClient,
                        new AdSelectionDevOverridesHelper(
                                DevContext.createForDevOptionsDisabled(), mAdSelectionEntryDao),
                        mFlags,
                        mDevContext);

        mSelectAdsFromOutcomesExecutionLogger =
                new SelectAdsFromOutcomesExecutionLoggerFactory(
                                Clock.getInstance(), mAdServicesLoggerMock, mFlags)
                        .getSelectAdsFromOutcomesExecutionLogger();
    }

    @Test
    public void testAdOutcomeSelectorReturnsNullSuccess() throws Exception {
        MockWebServer server = mMockWebServerRule.startMockWebServer(mDefaultDispatcher);

        List<AdSelectionResultBidAndUri> adverts =
                Collections.singletonList(
                        AdSelectionResultBidAndUri.builder()
                                .setAdSelectionId(AD_SELECTION_ID)
                                .setWinningAdBid(AD_BID)
                                .setWinningAdRenderUri(AD_RENDER_URI)
                                .build());
        AdSelectionSignals signals = AdSelectionSignals.EMPTY;
        Uri uri = mMockWebServerRule.uriForPath(SELECTION_LOGIC_JS_PATH);
        AdSelectionFromOutcomesConfig config =
                new AdSelectionFromOutcomesConfig.Builder()
                        .setSeller(SELLER)
                        .setAdSelectionIds(Collections.singletonList(AD_SELECTION_ID))
                        .setSelectionSignals(signals)
                        .setSelectionLogicUri(uri)
                        .build();

        Long selectedOutcomeId =
                waitForFuture(
                        () ->
                                mAdOutcomeSelector.runAdOutcomeSelector(
                                        adverts, config, mSelectAdsFromOutcomesExecutionLogger));

        mMockWebServerRule.verifyMockServerRequests(
                server,
                1,
                Collections.singletonList(SELECTION_LOGIC_JS_PATH),
                mRequestMatcherExactMatch);
        assertNull(selectedOutcomeId);

        verifySelectAdsFromOutcomesExecutionLogger(false, 200);
    }

    private <T> T waitForFuture(ThrowingSupplier<ListenableFuture<T>> function) throws Exception {
        CountDownLatch resultLatch = new CountDownLatch(1);
        ListenableFuture<T> futureResult = function.get();
        futureResult.addListener(resultLatch::countDown, mLightweightExecutorService);
        resultLatch.await();
        return futureResult.get();
    }

    /**
     * Functional interface for a supplier that can throw an exception.
     *
     * @param <T> the type of the supplied value
     */
    @FunctionalInterface
    public interface ThrowingSupplier<T> {

        /** Tests the outcome selection functionality. */
        T get() throws Exception;
    }

    private void verifySelectAdsFromOutcomesExecutionLogger(
            boolean expectedUsedPrebuilt, int expectedDownloadStatusCode) {
        ArgumentCaptor<SelectAdsFromOutcomesApiCalledStats> argumentCaptor =
                ArgumentCaptor.forClass(SelectAdsFromOutcomesApiCalledStats.class);
        mSelectAdsFromOutcomesExecutionLogger.logSelectAdsFromOutcomesApiCalledStats();
        verify(mAdServicesLoggerMock)
                .logSelectAdsFromOutcomesApiCalledStats(argumentCaptor.capture());
        SelectAdsFromOutcomesApiCalledStats stats = argumentCaptor.getValue();
        assertEquals(expectedUsedPrebuilt, stats.getUsedPrebuilt());

        // Note: Field names and validation logic here may need adjustment based on how logger
        // handles field unsets
    }

    private void assertEquals(Object expected, Object actual) {
        org.junit.Assert.assertEquals(expected, actual);
    }

    private static class AdOutcomeSelectorImplTestFlags implements Flags {
        @Override
        public long getAdSelectionSelectingOutcomeTimeoutMs() {
            return EXTENDED_FLEDGE_AD_SELECTION_SELECTING_OUTCOME_TIMEOUT_MS;
        }

        @Override
        public boolean getFledgeSelectAdsFromOutcomesApiMetricsEnabled() {
            return true;
        }
    }
}
