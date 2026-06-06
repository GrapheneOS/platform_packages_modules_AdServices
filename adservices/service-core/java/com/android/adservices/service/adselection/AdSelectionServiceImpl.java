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

import static android.adservices.common.AdServicesStatusUtils.STATUS_ADSERVICES_DISABLED;

import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__API_NAME_UNKNOWN;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__OVERRIDE_AD_SELECTION_CONFIG_REMOTE_INFO;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__REMOVE_AD_SELECTION_CONFIG_REMOTE_INFO_OVERRIDE;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__REPORT_IMPRESSION;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__REPORT_INTERACTION;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__RESET_ALL_AD_SELECTION_CONFIG_REMOTE_OVERRIDES;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__UPDATE_AD_COUNTER_HISTOGRAM;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR;
import static com.android.adservices.service.stats.AdServicesStatsLog.AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE;

import android.adservices.adselection.AdSelectionCallback;
import android.adservices.adselection.AdSelectionConfig;
import android.adservices.adselection.AdSelectionFromOutcomesConfig;
import android.adservices.adselection.AdSelectionFromOutcomesInput;
import android.adservices.adselection.AdSelectionInput;
import android.adservices.adselection.AdSelectionOverrideCallback;
import android.adservices.adselection.AdSelectionService;
import android.adservices.adselection.GetAdSelectionDataCallback;
import android.adservices.adselection.GetAdSelectionDataInput;
import android.adservices.adselection.PerBuyerDecisionLogic;
import android.adservices.adselection.PersistAdSelectionResultCallback;
import android.adservices.adselection.PersistAdSelectionResultInput;
import android.adservices.adselection.RemoveAdCounterHistogramOverrideInput;
import android.adservices.adselection.ReportImpressionCallback;
import android.adservices.adselection.ReportImpressionInput;
import android.adservices.adselection.ReportInteractionCallback;
import android.adservices.adselection.ReportInteractionInput;
import android.adservices.adselection.SetAdCounterHistogramOverrideInput;
import android.adservices.adselection.SetAppInstallAdvertisersCallback;
import android.adservices.adselection.SetAppInstallAdvertisersInput;
import android.adservices.adselection.UpdateAdCounterHistogramCallback;
import android.adservices.adselection.UpdateAdCounterHistogramInput;
import android.adservices.common.AdSelectionSignals;
import android.adservices.common.CallerMetadata;
import android.adservices.common.FledgeErrorResponse;
import android.annotation.Hide;
import android.annotation.NonNull;
import android.content.Context;
import android.os.Build;
import android.os.RemoteException;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import com.android.adservices.LogUtil;
import com.android.adservices.service.DebugFlags;
import com.android.adservices.service.common.BinderFlagReader;
import com.android.adservices.service.devapi.DevContext;
import com.android.adservices.service.devapi.DevContextFilter;
import com.android.adservices.service.stats.AdServicesLogger;
import com.android.adservices.service.stats.AdServicesLoggerImpl;
import com.android.adservices.service.stats.AdServicesStatsLog;
import com.android.adservices.service.stats.AdsRelevanceStatusUtils;
import com.android.internal.annotations.VisibleForTesting;

import java.util.Objects;

/**
 * Implementation of {@link AdSelectionService}.
 */
@Hide
@RequiresApi(Build.VERSION_CODES.S)
public class AdSelectionServiceImpl extends AdSelectionService.Stub {

    @NonNull private final DevContextFilter mDevContextFilter;
    @NonNull private final AdServicesLogger mAdServicesLogger;

    @VisibleForTesting
    public AdSelectionServiceImpl(
            @NonNull DevContextFilter devContextFilter,
            @NonNull AdServicesLogger adServicesLogger) {
        Objects.requireNonNull(devContextFilter);
        Objects.requireNonNull(adServicesLogger);

        mDevContextFilter = devContextFilter;
        mAdServicesLogger = adServicesLogger;
    }

    /** Creates a new instance of {@link AdSelectionServiceImpl}. */
    @SuppressWarnings("AvoidStaticContext") // Factory method
    public static AdSelectionServiceImpl create(@NonNull Context context) {
        LogUtil.d("AdSelectionServiceImpl create");
        return new AdSelectionServiceImpl(
                DevContextFilter.create(
                        context,
                        BinderFlagReader.readFlag(
                                () ->
                                        DebugFlags.getInstance()
                                                .getDeveloperSessionFeatureEnabled())),
                AdServicesLoggerImpl.getInstance());
    }

    @Override
    public void getAdSelectionData(
            GetAdSelectionDataInput inputParams,
            CallerMetadata callerMetadata,
            GetAdSelectionDataCallback callback)
            throws RemoteException {
        // Logs API deprecated.
        logStatsdForDeprecation(
                inputParams.getCallerPackageName(),
                AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__GET_AD_SELECTION_DATA);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void persistAdSelectionResult(
            PersistAdSelectionResultInput inputParams,
            CallerMetadata callerMetadata,
            PersistAdSelectionResultCallback callback)
            throws RemoteException {
        // Logs API deprecated.
        logStatsdForDeprecation(
                inputParams.getCallerPackageName(),
                AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__PERSIST_AD_SELECTION_RESULT);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    // TODO(b/233116758): Validate all the fields inside the adSelectionConfig.
    @Override
    public void selectAds(
            @NonNull AdSelectionInput inputParams,
            @NonNull CallerMetadata callerMetadata,
            @NonNull AdSelectionCallback callback) {
        selectAds(inputParams, callerMetadata, callback, null);
    }

    /**
     * This method takes an extra callback which is triggered once all background tasks for ad
     * selection are complete. Only required for testing.
     */
    @VisibleForTesting
    public void selectAds(
            @NonNull AdSelectionInput inputParams,
            @NonNull CallerMetadata callerMetadata,
            @NonNull AdSelectionCallback partialCallback,
            @Nullable AdSelectionCallback fullCallback) {
        // Logs API deprecated.
        logStatsdForDeprecation(
                inputParams.getCallerPackageName(),
                AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__SELECT_ADS);

        // Sent back deprecation message throw callback
        try {
            partialCallback.onFailure(
                    new FledgeErrorResponse.Builder()
                            .setStatusCode(STATUS_ADSERVICES_DISABLED)
                            .build());
        } catch (RemoteException e) {
            LogUtil.e("Failed sending back deprecation message to client.");

            // logs CEL in case failed to send back response
            AdsRelevanceStatusUtils.logCelInsideBinderThread(
                    e,
                    AD_SERVICES_ERROR_REPORTED__ERROR_CODE__API_CALLBACK_ERROR,
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    /**
     * Returns an ultimate winner ad of given list of previous winner ads.
     *
     * @param inputParams includes list of outcomes, signals and uri to download selection logic
     * @param callerMetadata caller's metadata for stat logging
     * @param callback delivers the results via OutcomeReceiver
     */
    @Override
    public void selectAdsFromOutcomes(
            @NonNull AdSelectionFromOutcomesInput inputParams,
            @NonNull CallerMetadata callerMetadata,
            @NonNull AdSelectionCallback callback)
            throws RemoteException {
        // Logs API deprecated.
        logStatsdForDeprecation(
                inputParams.getCallerPackageName(),
                AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__SELECT_ADS_FROM_OUTCOMES);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void reportImpression(
            @NonNull ReportImpressionInput requestParams,
            @NonNull ReportImpressionCallback callback) {
        // Logs API deprecated.
        logStatsdForDeprecation(
                requestParams.getCallerPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__REPORT_IMPRESSION);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void reportInteraction(
            @NonNull ReportInteractionInput inputParams,
            @NonNull ReportInteractionCallback callback) {
        // Logs API deprecated.
        logStatsdForDeprecation(
                inputParams.getCallerPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__REPORT_INTERACTION);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void setAppInstallAdvertisers(
            @NonNull SetAppInstallAdvertisersInput request,
            @NonNull SetAppInstallAdvertisersCallback callback)
            throws RemoteException {
        // Logs API deprecated.
        logStatsdForDeprecation(
                request.getCallerPackageName(),
                AdServicesStatsLog.AD_SERVICES_API_CALLED__API_NAME__SET_APP_INSTALL_ADVERTISERS);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void updateAdCounterHistogram(
            @NonNull UpdateAdCounterHistogramInput inputParams,
            @NonNull UpdateAdCounterHistogramCallback callback) {
        // Logs API deprecated.
        logStatsdForDeprecation(
                inputParams.getCallerPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__UPDATE_AD_COUNTER_HISTOGRAM);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void overrideAdSelectionConfigRemoteInfo(
            @NonNull AdSelectionConfig adSelectionConfig,
            @NonNull String decisionLogicJS,
            @NonNull AdSelectionSignals trustedScoringSignals,
            @NonNull PerBuyerDecisionLogic perBuyerDecisionLogic,
            @NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__OVERRIDE_AD_SELECTION_CONFIG_REMOTE_INFO);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void removeAdSelectionConfigRemoteInfoOverride(
            @NonNull AdSelectionConfig adSelectionConfig,
            @NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__REMOVE_AD_SELECTION_CONFIG_REMOTE_INFO_OVERRIDE);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void resetAllAdSelectionConfigRemoteOverrides(
            @NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__RESET_ALL_AD_SELECTION_CONFIG_REMOTE_OVERRIDES);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void overrideAdSelectionFromOutcomesConfigRemoteInfo(
            @NonNull AdSelectionFromOutcomesConfig config,
            @NonNull String selectionLogicJs,
            @NonNull AdSelectionSignals selectionSignals,
            @NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        // Auto-generated variable name is too long for lint check
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__API_NAME_UNKNOWN);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void removeAdSelectionFromOutcomesConfigRemoteInfoOverride(
            @NonNull AdSelectionFromOutcomesConfig config,
            @NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        // Auto-generated variable name is too long for lint check
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__API_NAME_UNKNOWN);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void resetAllAdSelectionFromOutcomesConfigRemoteOverrides(
            @NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        // Auto-generated variable name is too long for lint check
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__API_NAME_UNKNOWN);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void setAdCounterHistogramOverride(
            @NonNull SetAdCounterHistogramOverrideInput inputParams,
            @NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        // Auto-generated variable name is too long for lint check
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__API_NAME_UNKNOWN);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void removeAdCounterHistogramOverride(
            @NonNull RemoveAdCounterHistogramOverrideInput inputParams,
            @NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        // Auto-generated variable name is too long for lint check
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__API_NAME_UNKNOWN);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    @Override
    public void resetAllAdCounterHistogramOverrides(@NonNull AdSelectionOverrideCallback callback) {
        DevContext devContext = mDevContextFilter.createDevContext();

        // Logs API deprecated.
        // Auto-generated variable name is too long for lint check
        logStatsdForDeprecation(
                devContext.getCallingAppPackageName(),
                AD_SERVICES_API_CALLED__API_NAME__API_NAME_UNKNOWN);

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
                    AD_SERVICES_ERROR_REPORTED__PPAPI_NAME__FLEDGE);
        }
    }

    private void logStatsdForDeprecation(String packageName, int apiName) {
        mAdServicesLogger.logFledgeApiCallStats(
                apiName, packageName, STATUS_ADSERVICES_DISABLED, /* latencyMs */ 0);
        LogUtil.e("Got in-coming calls but AdSelectionService APIs are deprecated.");
    }
}
