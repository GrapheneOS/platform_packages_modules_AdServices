/*
 * Copyright (C) 2021 The Android Open Source Project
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

package com.android.server.sdksandbox;

import static android.app.sdksandbox.SdkSandboxManager.LOAD_SDK_SDK_SANDBOX_DISABLED;
import static android.app.sdksandbox.SdkSandboxManager.REQUEST_SURFACE_PACKAGE_SDK_NOT_LOADED;
import static android.app.sdksandbox.SdkSandboxManager.SDK_SANDBOX_SERVICE;

import android.annotation.Hide;
import android.annotation.NonNull;
import android.annotation.Nullable;
import android.annotation.RequiresPermission;
import android.app.sdksandbox.AppOwnedSdkSandboxInterface;
import android.app.sdksandbox.ILoadSdkCallback;
import android.app.sdksandbox.IRequestSurfacePackageCallback;
import android.app.sdksandbox.ISdkSandboxManager;
import android.app.sdksandbox.ISdkSandboxProcessDeathCallback;
import android.app.sdksandbox.ISharedPreferencesSyncCallback;
import android.app.sdksandbox.LoadSdkException;
import android.app.sdksandbox.SandboxLatencyInfo;
import android.app.sdksandbox.SandboxedSdk;
import android.app.sdksandbox.SharedPreferencesUpdate;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.Log;

import com.android.adservices.AdServicesCommon;
import com.android.internal.annotations.GuardedBy;
import com.android.internal.annotations.VisibleForTesting;
import com.android.server.LocalManagerRegistry;
import com.android.server.SystemService;
import com.android.server.pm.PackageManagerLocal;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Collections;
import java.util.List;

/**
 * Implementation of {@link SdkSandboxManager}.
 */
@Hide
public class SdkSandboxManagerService extends ISdkSandboxManager.Stub {

    private static final String TAG = "SdkSandboxManager";
    private static final String SANDBOX_DISABLED_MSG = "SDK sandbox is disabled";

    private final Context mContext;
    private final Handler mHandler;
    private final SdkSandboxStorageManager mSdkSandboxStorageManager;

    @GuardedBy("mLock")
    private IBinder mAdServicesManager;

    @GuardedBy("mLock")
    private boolean mAdServicesManagerPublished;

    private final Object mLock = new Object();
    private final Injector mInjector;

    private final Object mPackageAddedBroadcastReceiverLock = new Object();
    @GuardedBy("mPackageAddedBroadcastReceiverLock")
    private BroadcastReceiver mPackageAddedBroadcastReceiver;

    static class Injector {
        private final Context mContext;
        private SdkSandboxManagerLocal mLocalManager;
        private final @Nullable String mAdServicesPackageName;
        private final @Nullable String mOnDevicePersonalizationPackageName;

        Injector(Context context) {
            mContext = context;
            mAdServicesPackageName = resolveAdServicesPackage(mContext);
            mOnDevicePersonalizationPackageName = resolveOnDevicePersonalizationPackage(mContext);
        }

        private static String resolveAdServicesPackage(Context context) {
            Intent serviceIntent = new Intent(AdServicesCommon.ACTION_TOPICS_SERVICE);
            List<ResolveInfo> resolveInfos =
                    querySystemServices(context.getPackageManager(), serviceIntent);
            ServiceInfo serviceInfo =
                    AdServicesCommon.resolveAdServicesService(
                            resolveInfos, serviceIntent.getAction());
            return serviceInfo != null ? serviceInfo.packageName : null;
        }

        private static String resolveOnDevicePersonalizationPackage(Context context) {
            Intent serviceIntent =
                    new Intent(AdServicesCommon.ACTION_ON_DEVICE_PERSONALIZATION_SERVICE);
            List<ResolveInfo> resolveInfos =
                    querySystemServices(context.getPackageManager(), serviceIntent);
            return resolveInfos == null || resolveInfos.size() != 1
                    ? null
                    : resolveInfos.get(0).serviceInfo.packageName;
        }

        private static List<ResolveInfo> querySystemServices(
                PackageManager pm, Intent serviceIntent) {
            return pm.queryIntentServices(
                    serviceIntent,
                    PackageManager.GET_SERVICES
                            | PackageManager.MATCH_SYSTEM_ONLY
                            | PackageManager.MATCH_DIRECT_BOOT_AWARE
                            | PackageManager.MATCH_DIRECT_BOOT_UNAWARE);
        }

        long elapsedRealtime() {
            return SystemClock.elapsedRealtime();
        }

        SdkSandboxShellCommand createShellCommand(
                SdkSandboxManagerService service,
                Context context,
                boolean supportsAdServicesShellCmd) {
            return new SdkSandboxShellCommand(service, context, supportsAdServicesShellCmd);
        }

        PackageManagerLocal getPackageManagerLocal() {
            return LocalManagerRegistry.getManager(PackageManagerLocal.class);
        }

        SdkSandboxStorageManager getSdkSandboxStorageManager() {
            return new SdkSandboxStorageManager(
                    mContext,
                    mLocalManager,
                    getPackageManagerLocal());
        }

        void setLocalManager(SdkSandboxManagerLocal localManager) {
            mLocalManager = localManager;
        }

        SdkSandboxManagerLocal getLocalManager() {
            return mLocalManager;
        }

        String getAdServicesPackageName() {
            return mAdServicesPackageName;
        }

        String getOnDevicePersonalizationPackageName() {
            return mOnDevicePersonalizationPackageName;
        }
    }

    SdkSandboxManagerService(Context context) {
        this(context, new Injector(context));
    }

    @VisibleForTesting
    SdkSandboxManagerService(Context context, Injector injector) {
        mContext = context;
        mInjector = injector;
        mInjector.setLocalManager(new LocalImpl());
        mSdkSandboxStorageManager = mInjector.getSdkSandboxStorageManager();

        HandlerThread handlerThread = new HandlerThread("SdkSandboxManagerServiceHandler");
        handlerThread.start();
        mHandler = new Handler(handlerThread.getLooper());

        registerBroadcastReceivers();
    }

    private void registerBroadcastReceivers() {
        registerPackageUpdateBroadcastReceiver();
    }

    void registerPackageUpdateBroadcastReceiver() {
        IntentFilter packageAddedIntentFilter = new IntentFilter();
        packageAddedIntentFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        packageAddedIntentFilter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        packageAddedIntentFilter.addDataScheme("package");
        BroadcastReceiver packageAddedIntentReceiver =
                new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        String packageName = intent.getData().getSchemeSpecificPart();
                        int uid = intent.getIntExtra(Intent.EXTRA_UID, -1);
                        CallingInfo callingInfo = new CallingInfo(uid, packageName);
                        mHandler.post(
                                () ->
                                        mSdkSandboxStorageManager.onPackageAddedOrUpdated(
                                                callingInfo));
                    }
                };

        synchronized (mPackageAddedBroadcastReceiverLock) {
            if (mPackageAddedBroadcastReceiver != null) {
                mContext.unregisterReceiver(mPackageAddedBroadcastReceiver);
            }
            mPackageAddedBroadcastReceiver = packageAddedIntentReceiver;
            mContext.registerReceiverForAllUsers(
                    packageAddedIntentReceiver,
                    packageAddedIntentFilter,
                    /* broadcastPermission= */ null,
                    /* scheduler= */ null,
                    Context.RECEIVER_EXPORTED);
        }
    }

    @Override
    public void addSdkSandboxProcessDeathCallback(
            String callingPackageName,
            SandboxLatencyInfo sandboxLatencyInfo,
            ISdkSandboxProcessDeathCallback callback) {
        // No-op
    }

    @Override
    public void removeSdkSandboxProcessDeathCallback(
            String callingPackageName,
            SandboxLatencyInfo sandboxLatencyInfo,
            ISdkSandboxProcessDeathCallback callback) {
        // No-op
    }

    @Override
    public void registerAppOwnedSdkSandboxInterface(
            String callingPackageName,
            AppOwnedSdkSandboxInterface appOwnedSdkSandboxInterface,
            SandboxLatencyInfo sandboxLatencyInfo) {
        // No-op
    }

    @Override
    public void unregisterAppOwnedSdkSandboxInterface(
            String callingPackageName, String name, SandboxLatencyInfo sandboxLatencyInfo) {
        // No-op
    }

    @Override
    public void loadSdk(
            String callingPackageName,
            IBinder appProcessToken,
            String sdkName,
            SandboxLatencyInfo sandboxLatencyInfo,
            Bundle params,
            ILoadSdkCallback callback) {
        try {
            sandboxLatencyInfo.setTimeSystemServerReceivedCallFromApp(mInjector.elapsedRealtime());
            sandboxLatencyInfo.setTimeSystemServerCallFinished(mInjector.elapsedRealtime());
            sandboxLatencyInfo.setSandboxStatus(
                    SandboxLatencyInfo.SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_APP_TO_SANDBOX);
            sandboxLatencyInfo.setTimeSystemServerCalledApp(mInjector.elapsedRealtime());
            callback.onLoadSdkFailure(
                    new LoadSdkException(LOAD_SDK_SDK_SANDBOX_DISABLED, SANDBOX_DISABLED_MSG),
                    sandboxLatencyInfo);
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to send onLoadSdkFailure", e);
        }
    }

    @Override
    public void unloadSdk(
            String callingPackageName, String sdkName, SandboxLatencyInfo sandboxLatencyInfo) {
        // No-op
    }

    @Override
    public void requestSurfacePackage(
            String callingPackageName,
            String sdkName,
            IBinder hostToken,
            int displayId,
            int width,
            int height,
            SandboxLatencyInfo sandboxLatencyInfo,
            Bundle params,
            IRequestSurfacePackageCallback callback) {
        try {
            sandboxLatencyInfo.setTimeSystemServerReceivedCallFromApp(mInjector.elapsedRealtime());
            callback.onSurfacePackageError(
                    REQUEST_SURFACE_PACKAGE_SDK_NOT_LOADED,
                    "SDK is not loaded",
                    sandboxLatencyInfo);
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to send onSurfacePackageError", e);
        }
    }

    @Override
    public List<AppOwnedSdkSandboxInterface> getAppOwnedSdkSandboxInterfaces(
            String callingPackageName, SandboxLatencyInfo sandboxLatencyInfo) {
        return Collections.emptyList();
    }

    @Override
    public List<SandboxedSdk> getSandboxedSdks(
            String callingPackageName, SandboxLatencyInfo sandboxLatencyInfo) {
        return Collections.emptyList();
    }

    @Override
    public void syncDataFromClient(
            String callingPackageName,
            SandboxLatencyInfo sandboxLatencyInfo,
            SharedPreferencesUpdate update,
            ISharedPreferencesSyncCallback callback) {
        // No-op
    }

    @Override
    public boolean isSdkSandboxServiceRunning(String callingPackageName) {
        return false;
    }

    @Override
    public void stopSdkSandbox(String callingPackageName) {
        // No-op
    }

    @Override
    public void logSandboxApiLatency(SandboxLatencyInfo sandboxLatencyInfo) {
        // No-op
    }

    @Override
    public void logSandboxActivityApiLatency(int method, int callResult, int latencyMillis) {
        // No-op
    }

    @Override
    public IBinder getAdServicesManager() {
        synchronized (mLock) {
            return mAdServicesManager;
        }
    }

    @VisibleForTesting(visibility = VisibleForTesting.Visibility.PRIVATE)
    void registerAdServicesManagerService(IBinder iBinder, boolean published) {
        Log.d(TAG, "registerAdServicesManagerService(): published=" + published);
        synchronized (mLock) {
            mAdServicesManager = iBinder;
            mAdServicesManagerPublished = published;
        }
    }

    @Override
    public int handleShellCommand(
            ParcelFileDescriptor in,
            ParcelFileDescriptor out,
            ParcelFileDescriptor err,
            String[] args) {
        boolean supportsAdServicesShellCmd = !mAdServicesManagerPublished;
        return mInjector
                .createShellCommand(this, mContext, supportsAdServicesShellCmd)
                .exec(
                        this,
                        in.getFileDescriptor(),
                        out.getFileDescriptor(),
                        err.getFileDescriptor(),
                        args);
    }

    @Override
    @RequiresPermission(android.Manifest.permission.DUMP)
    protected void dump(FileDescriptor fd, PrintWriter writer, String[] args) {
        mContext.enforceCallingPermission(android.Manifest.permission.DUMP, "Can't dump " + TAG);
        writer.println("SdkSandboxManagerService (Sandbox Disabled)");
    }

    public SdkSandboxManagerLocal getLocalManager() {
        return mInjector.getLocalManager();
    }

    void onUserUnlocking(int userId) {
        // No-op
    }

    void onUserStopping(int userId) {
        // No-op
    }

    private int getEffectiveTargetSdkVersion(int sdkSandboxUid)
            throws PackageManager.NameNotFoundException {
        final int appUid = Process.getAppUidForSdkSandboxUid(sdkSandboxUid);
        final String[] packages = mContext.getPackageManager().getPackagesForUid(appUid);
        if (packages == null || packages.length == 0) {
            throw new PackageManager.NameNotFoundException("No packages found for uid: " + appUid);
        }
        final ApplicationInfo appInfo =
                mContext.getPackageManager().getApplicationInfo(packages[0], 0);
        return appInfo.targetSdkVersion;
    }

    class LocalImpl implements SdkSandboxManagerLocal {

        @Override
        public void registerAdServicesManagerService(IBinder iBinder, boolean published) {
            SdkSandboxManagerService.this.registerAdServicesManagerService(iBinder, published);
        }

        @NonNull
        @Override
        public String getSdkSandboxProcessNameForInstrumentation(
                @NonNull ApplicationInfo clientAppInfo) {
            return clientAppInfo.packageName + "_sdk_sandbox";
        }

        @NonNull
        @Override
        public ApplicationInfo getSdkSandboxApplicationInfoForInstrumentation(
                @NonNull ApplicationInfo clientAppInfo, boolean isSdkInSandbox)
                throws PackageManager.NameNotFoundException {
            throw new PackageManager.NameNotFoundException(
                    "SDK Sandbox is deprecated and disabled.");
        }

        @Override
        public void notifyInstrumentationStarted(
                @NonNull String clientAppPackageName, int clientAppUid) {
            // No-op
        }

        @Override
        public void notifyInstrumentationFinished(
                @NonNull String clientAppPackageName, int clientAppUid) {
            // No-op
        }

        @Override
        public boolean isInstrumentationRunning(
                @NonNull String clientAppPackageName, int clientAppUid) {
            return false;
        }

        @Override
        public void enforceAllowedToSendBroadcast(@NonNull Intent intent) {
            // No-op
        }

        @Override
        public boolean canSendBroadcast(@NonNull Intent intent) {
            return true;
        }

        @Override
        public void enforceAllowedToStartActivity(@NonNull Intent intent) {
            // No-op
        }

        @Override
        public void enforceAllowedToStartOrBindService(@NonNull Intent intent) {
            // No-op
        }

        @Override
        public boolean canAccessContentProviderFromSdkSandbox(@NonNull ProviderInfo providerInfo) {
            return true;
        }

        @Override
        public void enforceAllowedToHostSandboxedActivity(
                @NonNull Intent intent, int clientAppUid, @NonNull String clientAppPackageName) {
            throw new SecurityException("SDK Sandbox is deprecated and disabled.");
        }

        @Override
        public boolean canRegisterBroadcastReceiver(
                @NonNull IntentFilter intentFilter, int flags, boolean onlyProtectedBroadcasts) {
            return true;
        }

        @Override
        public int getEffectiveTargetSdkVersion(int sdkSandboxUid)
                throws PackageManager.NameNotFoundException {
            return SdkSandboxManagerService.this.getEffectiveTargetSdkVersion(sdkSandboxUid);
        }
    }

    @Hide
    public static class Lifecycle extends SystemService {
        @VisibleForTesting(visibility = VisibleForTesting.Visibility.PRIVATE)
        SdkSandboxManagerService mService;

        public Lifecycle(Context context) {
            super(context);
            mService = new SdkSandboxManagerService(getContext());
        }

        @Override
        public void onStart() {
            publishBinderService(SDK_SANDBOX_SERVICE, mService);

            LocalManagerRegistry.addManager(
                    SdkSandboxManagerLocal.class, mService.getLocalManager());
        }

        @Override
        public void onUserUnlocking(TargetUser user) {
            final int userId = user.getUserHandle().getIdentifier();
            mService.onUserUnlocking(userId);
        }

        @Override
        public void onUserStopping(TargetUser user) {
            final int userId = user.getUserHandle().getIdentifier();
            mService.onUserStopping(userId);
        }
    }
}
