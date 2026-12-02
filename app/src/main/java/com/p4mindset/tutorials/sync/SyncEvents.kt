package com.p4mindset.tutorials.sync

import androidx.lifecycle.MutableLiveData

/** Fired (on any thread) each time a sync pulled/pushed successfully, so visible screens can reload. */
object SyncEvents {
    val completed = MutableLiveData<Long>()
}
