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

package com.android.adservices.service.adselection;

import static com.android.adservices.service.Flags.FLEDGE_CUSTOM_AUDIENCE_ACTIVE_TIME_WINDOW_MS;
import static com.android.dx.mockito.inline.extended.ExtendedMockito.doReturn;

import static org.junit.Assert.assertTrue;

import android.adservices.common.AdTechIdentifier;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;
import com.android.adservices.concurrency.AdServicesExecutors;
import com.android.adservices.service.FakeFlagsFactory;
import com.android.adservices.service.FlagsFactory;
import com.android.adservices.service.common.compat.PackageManagerCompatUtils;
import com.android.adservices.service.stats.GetAdSelectionDataApiCalledStats;
import com.android.modules.utils.testing.ExtendedMockitoRule.MockStatic;
import com.android.modules.utils.testing.ExtendedMockitoRule.SpyStatic;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

@SpyStatic(FlagsFactory.class)
@MockStatic(PackageManagerCompatUtils.class)
public final class BuyerInputGeneratorTest extends AdServicesExtendedMockitoTestCase {
    private static final boolean ENABLE_AD_FILTER = true;
    private static final boolean ENABLE_PERIODIC_SIGNALS = true;
    private static final long API_RESPONSE_TIMEOUT_SECONDS = 10_000L;
    private ExecutorService mLightweightExecutorService;
    private ExecutorService mBackgroundExecutorService;
    @Mock private FrequencyCapAdFilterer mFrequencyCapAdFiltererMock;
    @Mock private AppInstallAdFilterer mAppInstallAdFiltererMock;
    private BuyerInputGenerator mBuyerInputGenerator;

    private static final PayloadOptimizationContext PAYLOAD_OPTIMIZATION_CONTEXT_DISABLED =
            PayloadOptimizationContext.builder().build();

    @Mock GetAdSelectionDataApiCalledStats.Builder mStatsBuilderMock;

    @Before
    public void setUp() throws Exception {
        mLightweightExecutorService = AdServicesExecutors.getLightWeightExecutor();
        mBackgroundExecutorService = AdServicesExecutors.getBackgroundExecutor();

        mBuyerInputGenerator =
                new BuyerInputGenerator(
                        mFrequencyCapAdFiltererMock,
                        mLightweightExecutorService,
                        mBackgroundExecutorService,
                        FLEDGE_CUSTOM_AUDIENCE_ACTIVE_TIME_WINDOW_MS,
                        ENABLE_AD_FILTER,
                        ENABLE_PERIODIC_SIGNALS,
                        mAppInstallAdFiltererMock);

        // Required by CustomAudienceDao.
        doReturn(FakeFlagsFactory.getFlagsForTest()).when(FlagsFactory::getFlags);
    }

    @Test
    public void testBuyerInputGenerator_returnsEmptyBuyerInputs() throws Exception {
        Map<AdTechIdentifier, AuctionServerDataCompressor.CompressedData> buyerAndBuyerInputs =
                mBuyerInputGenerator
                        .createCompressedBuyerInputs(
                                PAYLOAD_OPTIMIZATION_CONTEXT_DISABLED, mStatsBuilderMock)
                        .get(API_RESPONSE_TIMEOUT_SECONDS, TimeUnit.MILLISECONDS);

        assertTrue(buyerAndBuyerInputs.isEmpty());
    }
}
