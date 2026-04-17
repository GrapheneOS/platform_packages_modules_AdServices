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

package com.android.adservices.service.customaudience;

import static android.adservices.common.AdServicesStatusUtils.STATUS_ADSERVICES_DISABLED;

import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__FETCH_AND_JOIN_CUSTOM_AUDIENCE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__JOIN_CUSTOM_AUDIENCE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__LEAVE_CUSTOM_AUDIENCE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__OVERRIDE_CUSTOM_AUDIENCE_REMOTE_INFO;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__REMOVE_CUSTOM_AUDIENCE_REMOTE_INFO_OVERRIDE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__RESET_ALL_CUSTOM_AUDIENCE_OVERRIDES;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__SCHEDULE_CUSTOM_AUDIENCE_UPDATE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FETCH_AND_JOIN_CUSTOM_AUDIENCE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__JOIN_CUSTOM_AUDIENCE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__LEAVE_CUSTOM_AUDIENCE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__PPAPI_NAME_UNSPECIFIED;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__SCHEDULE_CUSTOM_AUDIENCE_UPDATE;

import android.adservices.common.AdSelectionSignals;
import android.adservices.common.AdTechIdentifier;
import android.adservices.common.FledgeErrorResponse;
import android.adservices.customaudience.CustomAudience;
import android.adservices.customaudience.CustomAudienceOverrideCallback;
import android.adservices.customaudience.FetchAndJoinCustomAudienceCallback;
import android.adservices.customaudience.FetchAndJoinCustomAudienceInput;
import android.adservices.customaudience.ICustomAudienceCallback;
import android.adservices.customaudience.ICustomAudienceService;
import android.adservices.customaudience.ScheduleCustomAudienceUpdateCallback;
import android.adservices.customaudience.ScheduleCustomAudienceUpdateInput;
import android.annotation.NonNull;
import android.content.Context;
import android.os.Build;
import android.os.RemoteException;

import androidx.annotation.RequiresApi;

import com.android.adservices.LogUtil;
import com.android.adservices.service.DebugFlags;
import com.android.adservices.service.common.BinderFlagReader;
import com.android.adservices.service.devapi.DevContext;
import com.android.adservices.service.devapi.DevContextFilter;
import com.android.adservices.service.stats.AdServicesLogger;
import com.android.adservices.service.stats.AdServicesLoggerImpl;
import com.android.adservices.service.stats.AdsRelevanceStatusUtils;
import com.android.internal.annotations.VisibleForTesting;

import java.util.Objects;

/** Implementation of the Custom Audience service. */
@RequiresApi(Build.VERSION_CODES.S)
public class CustomAudienceServiceImpl extends ICustomAudienceService.Stub {
    @NonNull private final DevContextFilter mDevContextFilter;
    @NonNull private final AdServicesLogger mAdServicesLogger;

    private CustomAudienceServiceImpl(@NonNull Context context) {
        this(
                DevContextFilter.create(
                        context,
                        BinderFlagReader.readFlag(
                                () ->
                                        DebugFlags.getInstance()
                                                .getDeveloperSessionFeatureEnabled())),
                AdServicesLoggerImpl.getInstance());
    }

    /** Creates a new instance of {@link CustomAudienceServiceImpl}. */
    // TODO(b/311183933): Remove passed in Context from static method.
    @SuppressWarnings("AvoidStaticContext")
    public static CustomAudienceServiceImpl create(@NonNull Context context) {
        return new CustomAudienceServiceImpl(context);
    }

    @VisibleForTesting
    public CustomAudienceServiceImpl(
            @NonNull DevContextFilter devContextFilter,
            @NonNull AdServicesLogger adServicesLogger) {
        Objects.requireNonNull(devContextFilter);
        Objects.requireNonNull(adServicesLogger);

        mDevContextFilter = devContextFilter;
        mAdServicesLogger = adServicesLogger;
    }

    /**
     * Adds a user to a custom audience.
     *
     * @hide
     */
    @Override
    public void joinCustomAudience(
            @NonNull CustomAudience customAudience,
            @NonNull String ownerPackageName,
            @NonNull ICustomAudienceCallback callback) {

        // Logs API deprecated.
        logStatsdForDeprecation(
                ownerPackageName, AD_SERVICES_API_CALLED__API_NAME__JOIN_CUSTOM_AUDIENCE);

        // Send back deprecation message throw callback
        try {
            callback.onFailure(
                    new FledgeErrorResponse.Builder()
                            .setStatusCode(STATUS_ADSERVICES_DISABLED)
                            .build());
        } catch (RemoteException e) {
            LogUtil.e("Failed sending back deprecation message to client.");

            // logs CEL in case failed to send back response
            AdsRelevanceStatusUtils.logCelInsideBinderThread(
                    e,
                    AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR,
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__JOIN_CUSTOM_AUDIENCE);
        }
    }

    /**
     * Adds the user to the {@link CustomAudience} fetched from a {@code fetchUri}
     *
     * @hide
     */
    @Override
    public void fetchAndJoinCustomAudience(
            @NonNull FetchAndJoinCustomAudienceInput input,
            @NonNull FetchAndJoinCustomAudienceCallback callback) {

        // Logs API deprecated.
        logStatsdForDeprecation(
                input.getCallerPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__FETCH_AND_JOIN_CUSTOM_AUDIENCE);

        // Sent back deprecation message throw callback
        try {
            callback.onFailure(
                    new FledgeErrorResponse.Builder()
                            .setStatusCode(STATUS_ADSERVICES_DISABLED)
                            .build());
        } catch (RemoteException e) {
            LogUtil.e("Failed sending back deprecation message to client.");

            // logs CEL in case failed to send back response
            AdsRelevanceStatusUtils.logCelInsideBinderThread(
                    e,
                    AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR,
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FETCH_AND_JOIN_CUSTOM_AUDIENCE);
        }
    }

    @Override
    public void scheduleCustomAudienceUpdate(
            ScheduleCustomAudienceUpdateInput input,
            ScheduleCustomAudienceUpdateCallback callback) {

        // Logs API deprecated.
        logStatsdForDeprecation(
                input.getCallerPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__SCHEDULE_CUSTOM_AUDIENCE_UPDATE);

        // Sent back deprecation message throw callback
        try {
            callback.onFailure(
                    new FledgeErrorResponse.Builder()
                            .setStatusCode(STATUS_ADSERVICES_DISABLED)
                            .build());
        } catch (RemoteException e) {
            LogUtil.e("Failed sending back deprecation message to client.");

            // logs CEL in case failed to send back response
            AdsRelevanceStatusUtils.logCelInsideBinderThread(
                    e,
                    AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR,
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__SCHEDULE_CUSTOM_AUDIENCE_UPDATE);
        }
    }

    /**
     * Attempts to remove a user from a custom audience.
     *
     * @hide
     */
    @Override
    public void leaveCustomAudience(
            @NonNull String ownerPackageName,
            @NonNull AdTechIdentifier buyer,
            @NonNull String name,
            @NonNull ICustomAudienceCallback callback) {

        // Logs API deprecated.
        logStatsdForDeprecation(
                ownerPackageName, AD_SERVICES_API_CALLED__API_NAME__LEAVE_CUSTOM_AUDIENCE);

        // Sent back deprecation message throw callback
        try {
            callback.onFailure(
                    new FledgeErrorResponse.Builder()
                            .setStatusCode(STATUS_ADSERVICES_DISABLED)
                            .build());
        } catch (RemoteException e) {
            LogUtil.e("Failed sending back deprecation message to client.");

            // logs CEL in case failed to send back response
            AdsRelevanceStatusUtils.logCelInsideBinderThread(
                    e,
                    AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR,
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__LEAVE_CUSTOM_AUDIENCE);
        }
    }

    /**
     * Adds a custom audience override with the given information.
     *
     * <p>If the owner does not match the calling package name, fail silently.
     *
     * @hide
     */
    @Override
    public void overrideCustomAudienceRemoteInfo(
            @NonNull String owner,
            @NonNull AdTechIdentifier buyer,
            @NonNull String name,
            @NonNull String biddingLogicJS,
            long biddingLogicJsVersion,
            @NonNull AdSelectionSignals trustedBiddingSignals,
            @NonNull CustomAudienceOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__OVERRIDE_CUSTOM_AUDIENCE_REMOTE_INFO);

        // Sent back deprecation message throw callback
        try {
            callback.onFailure(
                    new FledgeErrorResponse.Builder()
                            .setStatusCode(STATUS_ADSERVICES_DISABLED)
                            .build());
        } catch (RemoteException e) {
            LogUtil.e("Failed sending back deprecation message to client.");

            // logs CEL in case failed to send back response
            AdsRelevanceStatusUtils.logCelInsideBinderThread(
                    e,
                    AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR,
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__PPAPI_NAME_UNSPECIFIED);
        }
    }

    /**
     * Removes a custom audience override with the given information.
     *
     * @hide
     */
    @Override
    public void removeCustomAudienceRemoteInfoOverride(
            @NonNull String owner,
            @NonNull AdTechIdentifier buyer,
            @NonNull String name,
            @NonNull CustomAudienceOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__REMOVE_CUSTOM_AUDIENCE_REMOTE_INFO_OVERRIDE);

        // Sent back deprecation message throw callback
        try {
            callback.onFailure(
                    new FledgeErrorResponse.Builder()
                            .setStatusCode(STATUS_ADSERVICES_DISABLED)
                            .build());
        } catch (RemoteException e) {
            LogUtil.e("Failed sending back deprecation message to client.");

            // logs CEL in case failed to send back response
            AdsRelevanceStatusUtils.logCelInsideBinderThread(
                    e,
                    AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR,
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__PPAPI_NAME_UNSPECIFIED);
        }
    }

    /**
     * Resets all custom audience overrides for a given caller.
     *
     * @hide
     */
    @Override
    public void resetAllCustomAudienceOverrides(@NonNull CustomAudienceOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__RESET_ALL_CUSTOM_AUDIENCE_OVERRIDES);

        // Sent back deprecation message throw callback
        try {
            callback.onFailure(
                    new FledgeErrorResponse.Builder()
                            .setStatusCode(STATUS_ADSERVICES_DISABLED)
                            .build());
        } catch (RemoteException e) {
            LogUtil.e("Failed sending back deprecation message to client.");

            // logs CEL in case failed to send back response
            AdsRelevanceStatusUtils.logCelInsideBinderThread(
                    e,
                    AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR,
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__PPAPI_NAME_UNSPECIFIED);
        }
    }

    private void logStatsdForDeprecation(String packageName, int apiName) {
        mAdServicesLogger.logFledgeApiCallStats(
                apiName, packageName, STATUS_ADSERVICES_DISABLED, /* latencyMs */ 0);
        LogUtil.e("Got in-coming calls but CustomAudienceService APIs are deprecated.");
    }
}
