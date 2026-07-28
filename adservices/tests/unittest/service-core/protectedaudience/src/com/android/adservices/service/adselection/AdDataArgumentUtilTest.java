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

import static com.android.adservices.service.js.JSScriptArgument.jsonArg;
import static com.android.adservices.service.js.JSScriptArgument.recordArg;
import static com.android.adservices.service.js.JSScriptArgument.stringArg;

import static com.google.common.truth.Truth.assertThat;

import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.mock;

import android.adservices.common.AdData;
import android.adservices.common.AdDataFixture;
import android.adservices.common.CommonFixture;

import androidx.test.filters.SmallTest;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

@SmallTest
public class AdDataArgumentUtilTest {
    private static final String AD_COUNTER_KEYS_FIELD_NAME = "ad_counter_keys";
    private static final AdDataArgumentUtil AD_DATA_ARGUMENT_UTIL =
            new AdDataArgumentUtil(
                    mock(AdCounterKeyCopier.class, invocation -> invocation.getArgument(0)));

    public static final AdData AD_DATA =
            AdDataFixture.getValidAdDataByBuyer(CommonFixture.VALID_BUYER_1, 0);
    public static final AdData AD_DATA_WITH_AD_COUNTER_KEYS =
            AdDataFixture.getValidAdDataBuilderByBuyer(CommonFixture.VALID_BUYER_1, 0)
                    .setAdCounterKeys(AdDataFixture.getAdCounterKeys())
                    .build();

    public static JSONObject aValidAdDataJson() throws JSONException {
        return new JSONObject()
                .put(AdDataArgumentUtil.RENDER_URI_FIELD_NAME, AD_DATA.getRenderUri())
                .put(AdDataArgumentUtil.METADATA_FIELD_NAME, new JSONObject(AD_DATA.getMetadata()));
    }

    public static JSONObject aValidAdDataWithAdCounterKeysJson() throws JSONException {
        return new JSONObject()
                .put(
                        AdDataArgumentUtil.RENDER_URI_FIELD_NAME,
                        AD_DATA_WITH_AD_COUNTER_KEYS.getRenderUri())
                .put(
                        AdDataArgumentUtil.METADATA_FIELD_NAME,
                        new JSONObject(AD_DATA_WITH_AD_COUNTER_KEYS.getMetadata()))
                .put(
                        AD_COUNTER_KEYS_FIELD_NAME,
                        new JSONArray(AD_DATA_WITH_AD_COUNTER_KEYS.getAdCounterKeys()));
    }

    @Test
    public void testShouldReadValidJSON() throws Exception {
        assertThat(AD_DATA_ARGUMENT_UTIL.parseJsonResponse(aValidAdDataJson())).isEqualTo(AD_DATA);
    }

    @Test
    public void testShouldFailIfAdDataHasInvalidMetadata() throws JSONException {
        JSONObject adDataWithInvalidMetadata =
                aValidAdDataJson().put(AdDataArgumentUtil.METADATA_FIELD_NAME, 10);
        assertThrows(
                IllegalArgumentException.class,
                () -> AD_DATA_ARGUMENT_UTIL.parseJsonResponse(adDataWithInvalidMetadata));
    }

    @Test
    public void testShouldFailIfAdDataIsMissingMetadata() throws JSONException {
        JSONObject adDataWithoutMetadata = aValidAdDataJson();
        adDataWithoutMetadata.remove(AdDataArgumentUtil.METADATA_FIELD_NAME);
        assertThrows(
                IllegalArgumentException.class,
                () -> AD_DATA_ARGUMENT_UTIL.parseJsonResponse(adDataWithoutMetadata));
    }

    @Test
    public void testShouldFailIfAdDataIsMissingRenderUri() throws JSONException {
        JSONObject adDataWithoutRenderUri = aValidAdDataJson();
        adDataWithoutRenderUri.remove(AdDataArgumentUtil.RENDER_URI_FIELD_NAME);
        assertThrows(
                IllegalArgumentException.class,
                () -> AD_DATA_ARGUMENT_UTIL.parseJsonResponse(adDataWithoutRenderUri));
    }

    @Test
    public void testConversionToScriptArgument() throws JSONException {
        assertThat(AD_DATA_ARGUMENT_UTIL.asScriptArgument("name", AD_DATA))
                .isEqualTo(
                        recordArg(
                                "name",
                                stringArg(
                                        AdDataArgumentUtil.RENDER_URI_FIELD_NAME,
                                        AD_DATA.getRenderUri().toString()),
                                jsonArg(
                                        AdDataArgumentUtil.METADATA_FIELD_NAME,
                                        AD_DATA.getMetadata())));
    }
}
