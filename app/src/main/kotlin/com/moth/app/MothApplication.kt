package com.moth.app

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.moth.app.measurement.ObservationOwner
import com.moth.app.measurement.ObservationOwnerProvider

/** One process-wide controller owns history for both Activity and gated observation service. */
class MothApplication : Application(), ViewModelStoreOwner, ObservationOwnerProvider {
    override val viewModelStore = ViewModelStore()
    val model: MothViewModel by lazy {
        ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(this))[MothViewModel::class.java]
    }
    override val observationOwner: ObservationOwner get() = model

    override fun onTerminate() {
        viewModelStore.clear()
        super.onTerminate()
    }
}
