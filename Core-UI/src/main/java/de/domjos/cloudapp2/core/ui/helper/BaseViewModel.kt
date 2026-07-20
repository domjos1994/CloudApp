/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.helper

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.domjos.cloudapp2.core.ui.SnackBarItem
import kotlinx.coroutines.ExperimentalCoroutinesApi

/**
 * ViewModel with helper methods to Log in the UI and the logger
 * @author Dominic Joas
 */
open class LogViewModel : ViewModel() {
    val message = MutableLiveData<String>()
    val resId = MutableLiveData<Int>()

    /**
     * Print an exception to the ui
     * @param ex the Exception
     * @param item the Class in which the Exception happens
     */
    protected fun printException(ex: Exception, item: Any) {
        Log.e(item.javaClass.name, ex.message, ex)
        this.message.postValue(ex.message)
    }

    /**
     * Print an exception to the ui
     * @param ex the Exception
     * @param resId the res id of the string
     * @param item the Class in which the Exception happens
     */
    protected fun printException(ex: Exception, resId: Int, item: Any) {
        Log.e(item.javaClass.name, ex.message, ex)
        this.resId.postValue(resId)
    }

    /**
     * Print a message to the ui
     * @param msg the Message
     * @param item the Class in which the message happens
     */
    protected fun printMessage(msg: String, item: Any) {
        Log.d(item.javaClass.name, msg)
        this.message.postValue(msg)
    }

    /**
     * Print a message to the ui
     * @param resId the res id of the string
     * @param item the Class in which the message happens
     */
    protected fun printMessage(resId: Int, item: Any) {
        Log.d(item.javaClass.name, "Post $resId")
        this.resId.postValue(resId)
    }

    companion object {

        /**
         * Initialize the Observer for the message and print a toast
         */
        @Composable
        fun Init(lvm: ViewModel, onPreMessage: (String) -> Unit = {}) {
            if(lvm is LogViewModel) {
                val context = LocalContext.current
                if(!lvm.message.hasObservers()) {
                    lvm.message.observe(LocalLifecycleOwner.current) {
                        if (it != null) {
                            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
                            onPreMessage(it)
                            lvm.message.value = null
                        }
                    }
                }
                if(!lvm.resId.hasObservers()) {
                    lvm.resId.observe(LocalLifecycleOwner.current) { res ->
                        res?.let {
                            Toast.makeText(context, res, Toast.LENGTH_LONG).show()
                            lvm.resId.value = null
                        }
                    }
                }
            }
        }
    }
}

open class LogSnackViewModel : ViewModel() {
    val snackBarItem = MutableLiveData<SnackBarItem>()

    /**
     * Print an exception to the ui
     * @param ex the Exception
     * @param item the Class in which the Exception happens
     */
    protected fun printException(ex: Exception, item: Any? = null) {
        Log.e(item?.javaClass?.name ?: this.javaClass.name, ex.message, ex)
        this.snackBarItem.postValue(SnackBarItem(ex.message ?: ex.toString(), "error"))
    }

    /**
     * Print an item to the ui
     * @param item the Class in which the Exception happens
     */
    protected fun printItem(item: SnackBarItem) {
        Log.e(item.javaClass.name, item.message)
        this.snackBarItem.postValue(item)
    }

    companion object {
        val printString: (Context, Int) -> String = { ctx, id ->
            ctx.getString(id)
        }


        /**
         * Initialize the Observer for the message and print a snackbar
         */
        @Composable
        fun Init(lvm: ViewModel, printMessage: (SnackBarItem) -> Unit) {
            if(lvm is LogSnackViewModel) {
                var id by remember { mutableIntStateOf(-1) }
                var string by remember { mutableStateOf("") }
                val context = LocalContext.current

                LaunchedEffect(id) {
                    if(id != -1) {
                        string = printString(context, id)
                    }
                }

                if(!lvm.snackBarItem.hasObservers()) {
                    lvm.snackBarItem.observe(LocalLifecycleOwner.current) {
                        if (it != null) {
                            var sn = it
                            try {
                                id = Integer.parseInt(it.message)
                                sn = it.copy(message = string)
                            } catch (_: Exception) {
                            }
                            printMessage(sn)
                            lvm.snackBarItem.value = null
                        }
                    }
                }
            }
        }
    }
}

abstract class ConnectivityViewModel: LogViewModel() {

    protected abstract fun init()

    fun isConnected(): Boolean {
        return IsConnected
    }

    companion object {
        protected var IsConnected: Boolean = false

        @OptIn(ExperimentalCoroutinesApi::class)
        @Composable
        fun Init(vm: ViewModel, onPreMessage: (String) -> Unit = {}) {
            val connection by connectivityState()
            IsConnected = connection === ConnectionState.Available
            LogViewModel.Init(vm, onPreMessage)

            LaunchedEffect(IsConnected) {
                (vm as ConnectivityViewModel).init()
            }
        }
    }
}

abstract class ConnectivitySnackViewModel: LogSnackViewModel() {

    protected abstract fun init()

    fun isConnected(): Boolean {
        return IsConnected
    }

    companion object {
        protected var IsConnected: Boolean = false

        @OptIn(ExperimentalCoroutinesApi::class)
        @Composable
        fun Init(vm: ViewModel, printMessage: (SnackBarItem) -> Unit) {
            val connection by connectivityState()
            IsConnected = connection === ConnectionState.Available
            LogSnackViewModel.Init(vm, printMessage)

            LaunchedEffect(IsConnected) {
                (vm as ConnectivitySnackViewModel).init()
            }
        }
    }
}