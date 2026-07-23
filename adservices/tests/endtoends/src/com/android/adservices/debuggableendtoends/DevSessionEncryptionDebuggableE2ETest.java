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

package com.android.adservices.debuggableendtoends;

import static android.adservices.adselection.AdSelectionConfigFixture.SELLER;

import static com.android.adservices.service.CommonDebugFlagsConstants.KEY_ADSERVICES_SHELL_COMMAND_ENABLED;
import static com.android.adservices.service.DebugFlagsConstants.KEY_DEVELOPER_SESSION_FEATURE_ENABLED;

import static com.google.common.truth.Truth.assertThat;

import static org.junit.Assert.assertThrows;

import android.adservices.adselection.GetAdSelectionDataOutcome;
import android.adservices.adselection.GetAdSelectionDataRequest;
import android.adservices.clients.adselection.AdSelectionClient;
import android.adservices.clients.customaudience.AdvertisingCustomAudienceClient;
import android.adservices.common.AdTechIdentifier;
import android.adservices.customaudience.CustomAudience;
import android.adservices.customaudience.CustomAudienceFixture;
import android.adservices.http.MockWebServerRule;
import android.net.Uri;

import androidx.test.core.app.ApplicationProvider;

import com.android.adservices.AdServicesEndToEndTestCase;
import com.android.adservices.LoggerFactory;
import com.android.adservices.common.AdServicesShellCommandHelper;
import com.android.adservices.common.AdservicesTestHelper;
import com.android.adservices.shared.testing.annotations.EnableDebugFlag;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

@Ignore("b/463382540")
@EnableDebugFlag(KEY_ADSERVICES_SHELL_COMMAND_ENABLED)
@EnableDebugFlag(KEY_DEVELOPER_SESSION_FEATURE_ENABLED)
public class DevSessionEncryptionDebuggableE2ETest extends AdServicesEndToEndTestCase {

    @Rule
    public MockWebServerRule mMockWebServerRule =
            MockWebServerRule.forHttps(
                    ApplicationProvider.getApplicationContext(),
                    "adservices_test_server.p12",
                    "adservices_test");

    private static final LoggerFactory.Logger sLogger = LoggerFactory.getLogger();
    private static final Executor CALLBACK_EXECUTOR = Executors.newCachedThreadPool();

    private static final AdTechIdentifier BUYER = AdTechIdentifier.fromString("localhost");
    private static final Uri COORDINATOR_ORIGIN_URI =
            Uri.parse("https://publickeyservice.pa.gcp.privacysandboxservices.com");
    private static final Uri INVALID_COORDINATOR_ORIGIN_URI = Uri.parse("https://example.com");

    private final AdvertisingCustomAudienceClient mCustomAudienceClient =
            new AdvertisingCustomAudienceClient.Builder()
                    .setContext(mContext)
                    .setExecutor(CALLBACK_EXECUTOR)
                    .build();

    private final AdSelectionClient mAdSelectionClient =
            new AdSelectionClient.Builder()
                    .setContext(mContext)
                    .setExecutor(CALLBACK_EXECUTOR)
                    .build();

    private final AdServicesShellCommandHelper mAdServicesShellCommandHelper =
            new AdServicesShellCommandHelper();

    @Before
    public void setup() throws Exception {
        AdservicesTestHelper.killAdservicesProcess(mContext);
    }

    @After
    public void tearDown() throws Exception {
        runDevSessionCommand(/* state= */ false, /* enableServerTestKeys= */ false);
    }

    @Test
    public void testGetAdSelectionData_devSessionProdKey_success() throws Exception {
        runDevSessionCommandAndAssert(/* state= */ true, /* enableServerTestKeys= */ false);

        // Join a custom audience
        CustomAudience customAudience =
                CustomAudienceFixture.getValidBuilderForBuyerFiltersWithAdRenderId(BUYER).build();
        mCustomAudienceClient.joinCustomAudience(customAudience).get();

        // Call getAdSelectionData
        GetAdSelectionDataRequest request =
                new GetAdSelectionDataRequest.Builder()
                        .setCoordinatorOriginUri(COORDINATOR_ORIGIN_URI)
                        .setSeller(SELLER)
                        .build();

        GetAdSelectionDataOutcome getAdSelectionDataOutcome =
                mAdSelectionClient.getAdSelectionData(request).get();

        byte[] encryptedAuctionResult = getAdSelectionDataOutcome.getAdSelectionData();
        assertThat(encryptedAuctionResult).isNotNull();
    }

    @Test
    public void testGetAdSelectionData_devSessionProdKey_invalidInputCoordinator_failure()
            throws Exception {
        runDevSessionCommandAndAssert(/* state= */ true, /* enableServerTestKeys= */ false);

        // Join a custom audience
        CustomAudience customAudience =
                CustomAudienceFixture.getValidBuilderForBuyerFiltersWithAdRenderId(BUYER).build();
        mCustomAudienceClient.joinCustomAudience(customAudience).get();

        // Call getAdSelectionData
        GetAdSelectionDataRequest request =
                new GetAdSelectionDataRequest.Builder()
                        .setCoordinatorOriginUri(INVALID_COORDINATOR_ORIGIN_URI)
                        .setSeller(SELLER)
                        .build();

        Exception exception =
                assertThrows(
                        ExecutionException.class,
                        () -> mAdSelectionClient.getAdSelectionData(request).get());
        assertThat(exception.getCause()).isInstanceOf(IllegalArgumentException.class);
    }

    private void runDevSessionCommandAndAssert(boolean state, boolean enableServerTestKeys) {
        assertThat(runDevSessionCommand(state, enableServerTestKeys)).isNotEmpty();
    }

    private String runDevSessionCommand(boolean state, boolean enableServerTestKeys) {
        sLogger.v("Starting setDevSession(%b, %b)", state, enableServerTestKeys);
        String result =
                mAdServicesShellCommandHelper.runCommand(
                        "adservices-api dev-session %s --erase-db %s",
                        state ? "start" : "end",
                        enableServerTestKeys ? "--enable-server-auction-test-keys" : "");
        sLogger.v("Completed setDevSession(%b, %b)", state, enableServerTestKeys);
        return result;
    }
}
