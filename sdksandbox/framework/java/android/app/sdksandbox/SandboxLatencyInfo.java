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

package android.app.sdksandbox;

import android.annotation.Hide;
import android.annotation.IntDef;
import android.annotation.NonNull;
import android.os.Parcel;
import android.os.Parcelable;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Objects;

/**
 * To be used to send sandbox latency information via callback
 */
@Hide
public final class SandboxLatencyInfo implements Parcelable {
    @IntDef(
            prefix = "METHOD_",
            value = {
                METHOD_UNSPECIFIED,
                METHOD_LOAD_SDK,
                METHOD_REQUEST_SURFACE_PACKAGE,
                METHOD_GET_SANDBOXED_SDKS,
                METHOD_SYNC_DATA_FROM_CLIENT,
                METHOD_UNLOAD_SDK,
                METHOD_ADD_SDK_SANDBOX_LIFECYCLE_CALLBACK,
                METHOD_REMOVE_SDK_SANDBOX_LIFECYCLE_CALLBACK,
                METHOD_GET_SANDBOXED_SDKS_VIA_CONTROLLER,
                METHOD_REGISTER_APP_OWNED_SDK_SANDBOX_INTERFACE,
                METHOD_UNREGISTER_APP_OWNED_SDK_SANDBOX_INTERFACE,
                METHOD_GET_APP_OWNED_SDK_SANDBOX_INTERFACES,
                METHOD_LOAD_SDK_VIA_CONTROLLER,
            })
    @Retention(RetentionPolicy.SOURCE)
    public @interface Method {}

    public static final int METHOD_UNSPECIFIED = 0;
    public static final int METHOD_LOAD_SDK = 1;
    public static final int METHOD_REQUEST_SURFACE_PACKAGE = 3;
    public static final int METHOD_GET_SANDBOXED_SDKS = 5;
    public static final int METHOD_SYNC_DATA_FROM_CLIENT = 6;
    public static final int METHOD_UNLOAD_SDK = 7;
    public static final int METHOD_ADD_SDK_SANDBOX_LIFECYCLE_CALLBACK = 8;
    public static final int METHOD_REMOVE_SDK_SANDBOX_LIFECYCLE_CALLBACK = 9;
    public static final int METHOD_GET_SANDBOXED_SDKS_VIA_CONTROLLER = 10;
    public static final int METHOD_REGISTER_APP_OWNED_SDK_SANDBOX_INTERFACE = 11;
    public static final int METHOD_UNREGISTER_APP_OWNED_SDK_SANDBOX_INTERFACE = 12;
    public static final int METHOD_GET_APP_OWNED_SDK_SANDBOX_INTERFACES = 13;
    public static final int METHOD_LOAD_SDK_VIA_CONTROLLER = 14;

    @IntDef(
            prefix = "SANDBOX_STATUS_",
            value = {
                SANDBOX_STATUS_SUCCESS,
                SANDBOX_STATUS_FAILED_AT_APP_TO_SYSTEM_SERVER,
                SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_APP_TO_SANDBOX,
                SANDBOX_STATUS_FAILED_AT_LOAD_SANDBOX,
                SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_TO_SANDBOX,
                SANDBOX_STATUS_FAILED_AT_SANDBOX,
                SANDBOX_STATUS_FAILED_AT_SDK,
                SANDBOX_STATUS_FAILED_AT_SANDBOX_TO_SYSTEM_SERVER,
                SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_SANDBOX_TO_APP,
                SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_TO_APP,
            })
    @Retention(RetentionPolicy.SOURCE)
    public @interface SandboxStatus {}

    public static final int SANDBOX_STATUS_SUCCESS = 1;
    public static final int SANDBOX_STATUS_FAILED_AT_APP_TO_SYSTEM_SERVER = 2;
    public static final int SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_APP_TO_SANDBOX = 3;
    public static final int SANDBOX_STATUS_FAILED_AT_LOAD_SANDBOX = 4;
    public static final int SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_TO_SANDBOX = 5;
    public static final int SANDBOX_STATUS_FAILED_AT_SANDBOX = 6;
    public static final int SANDBOX_STATUS_FAILED_AT_SDK = 7;
    public static final int SANDBOX_STATUS_FAILED_AT_SANDBOX_TO_SYSTEM_SERVER = 8;
    public static final int SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_SANDBOX_TO_APP = 9;
    public static final int SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_TO_APP = 10;

    @IntDef(
            prefix = "RESULT_CODE_",
            value = {
                RESULT_CODE_UNSPECIFIED,
                RESULT_CODE_LOAD_SDK_NOT_FOUND,
                RESULT_CODE_LOAD_SDK_ALREADY_LOADED,
                RESULT_CODE_LOAD_SDK_SDK_DEFINED_ERROR,
                RESULT_CODE_LOAD_SDK_SDK_SANDBOX_DISABLED,
                RESULT_CODE_LOAD_SDK_INTERNAL_ERROR,
                RESULT_CODE_SDK_SANDBOX_PROCESS_NOT_AVAILABLE
            })
    @Retention(RetentionPolicy.SOURCE)
    public @interface ResultCode {}

    public static final int RESULT_CODE_UNSPECIFIED = 0;
    public static final int RESULT_CODE_LOAD_SDK_NOT_FOUND = 1;
    public static final int RESULT_CODE_LOAD_SDK_ALREADY_LOADED = 2;
    public static final int RESULT_CODE_LOAD_SDK_SDK_DEFINED_ERROR = 3;
    public static final int RESULT_CODE_LOAD_SDK_SDK_SANDBOX_DISABLED = 4;
    public static final int RESULT_CODE_LOAD_SDK_INTERNAL_ERROR = 5;
    public static final int RESULT_CODE_SDK_SANDBOX_PROCESS_NOT_AVAILABLE = 6;

    private final @Method int mMethod;
    private @SandboxStatus int mSandboxStatus = SANDBOX_STATUS_SUCCESS;
    private @ResultCode int mResultCode = RESULT_CODE_UNSPECIFIED;

    public static final @NonNull Parcelable.Creator<SandboxLatencyInfo> CREATOR =
            new Parcelable.Creator<SandboxLatencyInfo>() {
                public SandboxLatencyInfo createFromParcel(Parcel in) {
                    return new SandboxLatencyInfo(in);
                }

                public SandboxLatencyInfo[] newArray(int size) {
                    return new SandboxLatencyInfo[size];
                }
            };

    public SandboxLatencyInfo(@Method int method) {
        mMethod = method;
    }

    public SandboxLatencyInfo() {
        mMethod = SandboxLatencyInfo.METHOD_UNSPECIFIED;
    }

    private SandboxLatencyInfo(Parcel in) {
        mMethod = in.readInt();
        // Consume legacy timing fields from parcel for IPC stability
        for (int i = 0; i < 12; i++) {
            in.readLong();
        }
        mSandboxStatus = in.readInt();
        mResultCode = in.readInt();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof SandboxLatencyInfo)) return false;
        SandboxLatencyInfo that = (SandboxLatencyInfo) object;
        return mMethod == that.mMethod
                && mSandboxStatus == that.mSandboxStatus
                && mResultCode == that.mResultCode;
    }

    @Override
    public int hashCode() {
        return Objects.hash(mMethod, mSandboxStatus, mResultCode);
    }

    @Override
    public void writeToParcel(@NonNull Parcel out, int flags) {
        out.writeInt(mMethod);
        // Write legacy timing fields to parcel for IPC stability
        for (int i = 0; i < 12; i++) {
            out.writeLong(-1L);
        }
        out.writeInt(mSandboxStatus);
        out.writeInt(mResultCode);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public @Method int getMethod() {
        return mMethod;
    }

    public void setTimeAppCalledSystemServer(long timeAppCalledSystemServer) {}

    public void setTimeSystemServerReceivedCallFromApp(long timeSystemServerReceivedCallFromApp) {}

    public void setTimeLoadSandboxStarted(long timeLoadSandboxStarted) {}

    public void setTimeSandboxLoaded(long timeSandboxLoaded) {}

    public long getTimeSystemServerCallFinished() {
        return -1L;
    }

    public void setTimeSystemServerCallFinished(long timeSystemServerCallFinished) {}

    public void setTimeSandboxReceivedCallFromSystemServer(
            long timeSandboxReceivedCallFromSystemServer) {}

    public void setTimeSandboxCalledSdk(long timeSandboxCalledSdk) {}

    public void setTimeSdkCallCompleted(long timeSdkCallCompleted) {}

    public long getTimeSandboxCalledSystemServer() {
        return -1L;
    }

    public void setTimeSandboxCalledSystemServer(long timeSandboxCalledSystemServer) {}

    public void setTimeSystemServerReceivedCallFromSandbox(
            long timeSystemServerReceivedCallFromSandbox) {}

    public void setTimeSystemServerCalledApp(long timeSystemServerCalledApp) {}

    public void setTimeAppReceivedCallFromSystemServer(long timeAppReceivedCallFromSystemServer) {}

    public void setSandboxStatus(@SandboxStatus int sandboxStatus) {
        mSandboxStatus = sandboxStatus;
    }

    public void setResultCode(@ResultCode int resultCode) {
        mResultCode = resultCode;
    }

    public int getAppToSystemServerLatency() {
        return -1;
    }

    public int getSystemServerAppToSandboxLatency() {
        return -1;
    }

    public int getLoadSandboxLatency() {
        return -1;
    }

    public int getSystemServerToSandboxLatency() {
        return -1;
    }

    public int getSandboxLatency() {
        return -1;
    }

    public int getSdkLatency() {
        return -1;
    }

    public int getSandboxToSystemServerLatency() {
        return -1;
    }

    public int getSystemServerSandboxToAppLatency() {
        return -1;
    }

    public int getSystemServerToAppLatency() {
        return -1;
    }

    public int getTotalCallLatency() {
        return -1;
    }

    public boolean isSuccessfulAtAppToSystemServer() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_APP_TO_SYSTEM_SERVER;
    }

    public boolean isSuccessfulAtSystemServerAppToSandbox() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_APP_TO_SANDBOX;
    }

    public boolean isSuccessfulAtLoadSandbox() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_LOAD_SANDBOX;
    }

    public boolean isSuccessfulAtSystemServerToSandbox() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_TO_SANDBOX;
    }

    public boolean isSuccessfulAtSdk() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_SDK;
    }

    public boolean isSuccessfulAtSandbox() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_SANDBOX;
    }

    public boolean isSuccessfulAtSandboxToSystemServer() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_SANDBOX_TO_SYSTEM_SERVER;
    }

    public boolean isSuccessfulAtSystemServerSandboxToApp() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_SANDBOX_TO_APP;
    }

    public boolean isSuccessfulAtSystemServerToApp() {
        return mSandboxStatus != SANDBOX_STATUS_FAILED_AT_SYSTEM_SERVER_TO_APP;
    }

    public boolean isTotalCallSuccessful() {
        return mSandboxStatus == SANDBOX_STATUS_SUCCESS;
    }

    public @ResultCode int getResultCode() {
        return mResultCode;
    }

    public long getTimeAppCalledSystemServer() {
        return -1L;
    }

    public long getTimeAppReceivedCallFromSystemServer() {
        return -1L;
    }
}
