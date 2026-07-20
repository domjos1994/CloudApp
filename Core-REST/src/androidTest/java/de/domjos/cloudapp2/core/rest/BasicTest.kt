/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest

import android.Manifest
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.rest.BuildConfig
import org.junit.BeforeClass
import org.junit.Rule


/**
 * Basic-Class to test REST-Classes
 * @author Dominic Joas
 */
open class BasicTest {

    // get rule to get internet permission
    @Rule
    @JvmField
    var runtimePermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.INTERNET)

    companion object {
        protected var context: Context? = null
        @JvmStatic
        protected var authentication: Authentication? = null
        @JvmStatic
        protected var authentication2: Authentication? = null

        /**
         * Read connection
         * and initialize authentication
         */
        @JvmStatic
        @BeforeClass
        fun before() {
            this.context = InstrumentationRegistry.getInstrumentation().targetContext

            authentication = Authentication(
                1L, "N28", BuildConfig.url,
                BuildConfig.username, BuildConfig.password,
                true, "", null
            )
            authentication2 = Authentication(
                1L, "N28", BuildConfig.url,
                BuildConfig.username2, BuildConfig.password2,
                true, "", null
            )
        }
    }
}