/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TestQRCode {


    @Test
    fun testQRCodeReading() {
        val server = "https://test.de"
        val user = "test"
        val pwd = "test12345678"
        val code = "nc://login/user:$user&password:$pwd&server:$server"

        val cls = QRCode(code)

        Assert.assertEquals(user, cls.user)
        Assert.assertEquals(pwd, cls.pwd)
        Assert.assertEquals(server, cls.url)
    }
}