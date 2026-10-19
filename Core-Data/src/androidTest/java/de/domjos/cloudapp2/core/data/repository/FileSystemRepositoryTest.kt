/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.ImageHelper
import junit.framework.TestCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
import javax.inject.Inject

@HiltAndroidTest
class FileSystemRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var fileSystemRepository: FileSystemRepository

    private lateinit var context: Context

    @Before
    fun before() {
        context = ApplicationProvider.getApplicationContext()
        hiltRule.inject()
    }

    @Test
    fun createFileTest() {
        val path = fileSystemRepository.parentPath()
        if(!File(path).exists()) {
            File(path).mkdirs()
        }
        Assert.assertTrue(File(path).exists())

        val bitmapData = ImageHelper.convertResourceToByteArray(
            R.drawable.baseline_video_file_24,
            context
        )
        val f = "${path}/video.png"
        val file = fileSystemRepository.create(f, true, bitmapData)
        Assert.assertTrue(file)
        Assert.assertTrue(File(f).exists())

        fileSystemRepository.delete(f)
        TestCase.assertFalse(File(f).exists())
    }

    @Test
    fun deleteFolderRecursiveTest() {
        val path = fileSystemRepository.parentPath()
        TestCase.assertNotNull(path)

        fileSystemRepository.create(path, false)
        Assert.assertTrue(File(path).exists())

        val bitmapData = ImageHelper.convertResourceToByteArray(
            R.drawable.baseline_video_file_24,
            context
        )
        val f = "${path}/video.png"
        val file = fileSystemRepository.create(f, true, bitmapData)
        Assert.assertTrue(file)
        Assert.assertTrue(File(f).exists())

        val folder = "${path}/folder"
        fileSystemRepository.create(folder, false)
        Assert.assertTrue(File(folder).exists())

        val f2 = "${folder}/video.png"
        val file2 = fileSystemRepository.create(f2, true, bitmapData)
        Assert.assertTrue(file2)
        Assert.assertTrue(File(f2).exists())

        fileSystemRepository.deleteAll()
        TestCase.assertFalse(File(path).exists())

    }
}