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

import static org.junit.Assert.assertThrows;

import android.adservices.adselection.ObliviousHttpEncryptorWithSeedImpl;

import androidx.room.Room;

import com.android.adservices.common.AdServicesExtendedMockitoTestCase;
import com.android.adservices.concurrency.AdServicesExecutors;
import com.android.adservices.data.adselection.AdSelectionServerDatabase;
import com.android.adservices.data.adselection.EncryptionContextDao;
import com.android.adservices.service.FlagsFactory;
import com.android.adservices.service.adselection.encryption.ObliviousHttpEncryptor;
import com.android.adservices.service.devapi.DevContext;
import com.android.modules.utils.testing.ExtendedMockitoRule.SpyStatic;

import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;

@SpyStatic(FlagsFactory.class)
public final class ObliviousHttpEncryptorWithSeedImplTest
        extends AdServicesExtendedMockitoTestCase {
    private ExecutorService mLightweightExecutor;
    private EncryptionContextDao mEncryptionContextDao;
    private DevContext mDevContext;

    @Before
    public void setUp() {
        mLightweightExecutor = AdServicesExecutors.getLightWeightExecutor();
        mEncryptionContextDao =
                Room.inMemoryDatabaseBuilder(mContext, AdSelectionServerDatabase.class)
                        .build()
                        .encryptionContextDao();
        mDevContext = DevContext.builder(mPackageName).setDeviceDevOptionsEnabled(true).build();

        mocker.mockGetFlags(mMockFlags);
    }

    @Test
    public void test_encryptBytes_throwsException() throws Exception {
        String seed = "wwwwwwwwwwwwwwwwwwwwwwwwwwwwwwww";
        byte[] seedBytes = seed.getBytes(StandardCharsets.US_ASCII);
        ObliviousHttpEncryptor encryptor =
                new ObliviousHttpEncryptorWithSeedImpl(
                        mEncryptionContextDao,
                        seedBytes,
                        mLightweightExecutor);

        String plainText = "test request 1";
        byte[] plainTextBytes = plainText.getBytes(StandardCharsets.US_ASCII);

        assertThrows(
                UnsupportedOperationException.class,
                () -> {
                    try {
                        encryptor.encryptBytes(plainTextBytes, 1L, 1000L, null, mDevContext).get();
                    } catch (ExecutionException e) {
                        throw e.getCause();
                    }
                });
    }

    @Test
    public void test_decryptBytes_invalidEncryptedBytes() {
        String seed = "wwwwwwwwwwwwwwwwwwwwwwwwwwwwwwww";
        byte[] seedBytes = seed.getBytes(StandardCharsets.US_ASCII);
        ObliviousHttpEncryptor encryptor =
                new ObliviousHttpEncryptorWithSeedImpl(
                        mEncryptionContextDao,
                        seedBytes,
                        mLightweightExecutor);
        assertThrows(NullPointerException.class, () -> encryptor.decryptBytes(null, 1L));
    }
}
