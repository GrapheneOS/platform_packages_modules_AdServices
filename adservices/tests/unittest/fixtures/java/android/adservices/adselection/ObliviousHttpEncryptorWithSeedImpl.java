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

package android.adservices.adselection;

import android.annotation.NonNull;
import android.net.Uri;

import androidx.annotation.Nullable;

import com.android.adservices.LoggerFactory;
import com.android.adservices.data.adselection.EncryptionContextDao;
import com.android.adservices.ohttp.ObliviousHttpClient;
import com.android.adservices.ohttp.ObliviousHttpRequestContext;
import com.android.adservices.service.adselection.encryption.ObliviousHttpEncryptor;
import com.android.adservices.service.adselection.encryption.ObliviousHttpRequestContextMarshaller;
import com.android.adservices.service.devapi.DevContext;

import com.google.common.util.concurrent.FluentFuture;

import java.util.Objects;
import java.util.concurrent.ExecutorService;

public class ObliviousHttpEncryptorWithSeedImpl implements ObliviousHttpEncryptor {
    private static final LoggerFactory.Logger sLogger = LoggerFactory.getFledgeLogger();
    private final ObliviousHttpRequestContextMarshaller mObliviousHttpRequestContextMarshaller;
    private final byte[] mSeed;

    private final ExecutorService mLightweightExecutor;

    public ObliviousHttpEncryptorWithSeedImpl(
            @NonNull EncryptionContextDao encryptionContextDao,
            @NonNull byte[] seed,
            @NonNull ExecutorService lightweightExecutor) {
        Objects.requireNonNull(encryptionContextDao);
        Objects.requireNonNull(seed);
        Objects.requireNonNull(lightweightExecutor);

        mObliviousHttpRequestContextMarshaller =
                new ObliviousHttpRequestContextMarshaller(encryptionContextDao);
        mSeed = seed;
        mLightweightExecutor = lightweightExecutor;
    }

    /** Encrypts the given byte and stores the encryption context data keyed by given contextId */
    @Override
    public FluentFuture<byte[]> encryptBytes(
            byte[] plainText,
            long contextId,
            long keyFetchTimeoutMs,
            @Nullable Uri coordinatorUri,
            DevContext devContext) {
        return FluentFuture.from(
                com.google.common.util.concurrent.Futures.immediateFailedFuture(
                        new UnsupportedOperationException()));
    }
    /**
     * Decrypts the given bytes using context stored in the DB keyed by the given storedContextId.
     */
    @Override
    public byte[] decryptBytes(byte[] encryptedBytes, long storedContextId) {
        Objects.requireNonNull(encryptedBytes);
        try {
            ObliviousHttpRequestContext context =
                    mObliviousHttpRequestContextMarshaller.getAuctionOblivioushttpRequestContext(
                            storedContextId);
            Objects.requireNonNull(context);
            LoggerFactory.getFledgeLogger().v("Key context - " + context);
            ObliviousHttpClient client = ObliviousHttpClient.create(context.keyConfig());

            return client.decryptObliviousHttpResponse(encryptedBytes, context);
        } catch (Exception e) {
            sLogger.e("Unexpected error during decryption");
            throw new RuntimeException(e);
        }
    }
}
