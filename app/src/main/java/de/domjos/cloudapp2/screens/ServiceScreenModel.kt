/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import de.domjos.cloudapp2.background.AbstractService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.Date
import kotlin.reflect.KClass

class ServiceScreenModel(private val scope: CoroutineScope) {
    private var _service = WeakReference<AbstractService?>(null)
    private var _isBound = false
    private var _job: Job? = null

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy

    private val _progress = MutableStateFlow(0.0f)
    val progress: StateFlow<Float> = _progress

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message

    private val _start = MutableStateFlow<Date?>(null)
    val start: StateFlow<Date?> = _start

    private val _end = MutableStateFlow<Date?>(null)
    val end: StateFlow<Date?> = _end

    private val _connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? AbstractService.LocalBinder ?: return
            _service = WeakReference(binder.getService())
            _isBound = true

            _service.get()?.let { oldService ->
                _isBusy.value = oldService.isBusy.value
                _progress.value = oldService.progress.value
                _message.value = oldService.message.value
                _start.value = oldService.started.value
                _end.value = oldService.ended.value

                _job?.cancel()

                _job = scope.launch {
                    launch { oldService.isBusy.collect { _isBusy.value = it } }
                    launch { oldService.progress.collect { _progress.value = it } }
                    launch { oldService.message.collect { _message.value = it } }
                    launch { oldService.started.collect { _start.value = it } }
                    launch { oldService.ended.collect { _end.value = it } }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            _service = WeakReference(null)
            _isBound = false
            _job?.cancel()
        }
    }

    fun bindService(context: Context, cls: KClass<*>) {
        val intent = Intent(context, cls.java)
        intent.putExtra(AbstractService.INTERNAL_SERVICE, true)

        if(!_isBound) {
            context.startService(intent)
        }

        context.bindService(intent, _connection, Context.BIND_AUTO_CREATE)

        _service.get()?.let { service ->
            _isBusy.value = service.isBusy.value
            _progress.value = service.progress.value
            _message.value = service.message.value
            _start.value = service.started.value
            _end.value = service.ended.value
        }
    }

    fun unbindService(context: Context) {
        if (_isBound) {
            context.unbindService(_connection)
            _isBound = false
        }
    }

    fun startTask() {
        _service.get()?.startTask()
    }

    fun stopTask() {
        _service.get()?.stopTask()
    }
}