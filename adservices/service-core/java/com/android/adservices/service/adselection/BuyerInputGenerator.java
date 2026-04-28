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

import android.adservices.adselection.PerBuyerConfiguration;
import android.adservices.common.AdTechIdentifier;
import android.annotation.NonNull;

import com.android.adservices.data.customaudience.DBCustomAudience;
import com.android.adservices.data.signals.DBEncodedPayload;
import com.android.adservices.service.proto.bidding_auction_servers.BiddingAuctionServers.BuyerInput;
import com.android.adservices.service.stats.GetAdSelectionDataApiCalledStats;

import com.google.common.util.concurrent.FluentFuture;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListeningExecutorService;
import com.google.common.util.concurrent.MoreExecutors;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;

/** Generates {@link BuyerInput} proto from device custom audience info. */
public class BuyerInputGenerator {

    @NonNull private final FrequencyCapAdFilterer mFrequencyCapAdFilterer;
    @NonNull private final AppInstallAdFilterer mAppInstallAdFilterer;
    @NonNull private final ListeningExecutorService mLightweightExecutorService;
    @NonNull private final ListeningExecutorService mBackgroundExecutorService;
    private final long mCustomAudienceActiveTimeWindowInMs;
    private final boolean mEnableAdFilter;
    private final boolean mEnableProtectedSignals;

    public BuyerInputGenerator(
            @NonNull final FrequencyCapAdFilterer frequencyCapAdFilterer,
            @NonNull final ExecutorService lightweightExecutorService,
            @NonNull final ExecutorService backgroundExecutorService,
            long customAudienceActiveTimeWindowInMs,
            boolean enableAdFilter,
            boolean enableProtectedSignals,
            @NonNull final AppInstallAdFilterer appInstallAdFilterer) {
        Objects.requireNonNull(frequencyCapAdFilterer);
        Objects.requireNonNull(lightweightExecutorService);
        Objects.requireNonNull(backgroundExecutorService);
        Objects.requireNonNull(appInstallAdFilterer);

        mFrequencyCapAdFilterer = frequencyCapAdFilterer;
        mLightweightExecutorService = MoreExecutors.listeningDecorator(lightweightExecutorService);
        mBackgroundExecutorService = MoreExecutors.listeningDecorator(backgroundExecutorService);

        mCustomAudienceActiveTimeWindowInMs = customAudienceActiveTimeWindowInMs;
        mEnableAdFilter = enableAdFilter;
        mEnableProtectedSignals = enableProtectedSignals;
        mAppInstallAdFilterer = appInstallAdFilterer;
    }

    /**
     * Creates {@link BuyerInput} class from {@link DBCustomAudience} entries to be sent to bidding
     * and auction servers.
     *
     * @return a map of buyer name and {@link BuyerInput}
     */
    public FluentFuture<Map<AdTechIdentifier, AuctionServerDataCompressor.CompressedData>>
            createCompressedBuyerInputs(
                    @NonNull PayloadOptimizationContext payloadOptimizationContext,
                    @NonNull GetAdSelectionDataApiCalledStats.Builder statsBuilder) {
        return FluentFuture.from(Futures.immediateFuture(Collections.emptyMap()));
    }

    private Map<AdTechIdentifier, AuctionServerDataCompressor.CompressedData>
            generateCompressedBuyerInputFromDBCAsAndEncodedSignals(
                    @NonNull final List<DBCustomAudience> dbCustomAudiences,
                    @NonNull final Map<AdTechIdentifier, DBEncodedPayload> encodedPayloadMap,
                    @NonNull PayloadOptimizationContext payloadOptimizationContext,
                    @NonNull GetAdSelectionDataApiCalledStats.Builder statsBuilder) {
        return Collections.emptyMap();
    }

    private ListenableFuture<List<DBCustomAudience>> getBuyersCustomAudience(
            List<PerBuyerConfiguration> perBuyerConfigurations) {
        return Futures.immediateFuture(Collections.emptyList());
    }

    private List<DBCustomAudience> getFilteredCustomAudiences(
            @NonNull final List<DBCustomAudience> dbCustomAudiences) {
        return Collections.emptyList();
    }

    private ListenableFuture<Map<AdTechIdentifier, DBEncodedPayload>> getAllEncodedProtectedSignals(
            List<PerBuyerConfiguration> perBuyerConfigurations) {
        return Futures.immediateFuture(Collections.emptyMap());
    }
}
