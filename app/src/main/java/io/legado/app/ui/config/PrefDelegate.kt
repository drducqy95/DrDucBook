package io.legado.app.ui.config

import androidx.lifecycle.LifecycleOwner

typealias PrefDelegate<T> = io.legado.app.help.config.PrefDelegate<T>
typealias PrefStateDelegate<T> = io.legado.app.help.config.PrefStateDelegate<T>

fun <T> prefDelegate(
    key: String,
    defaultValue: T,
    lifecycleOwner: LifecycleOwner? = null,
    sync: Boolean = false,
    onValueChange: ((T) -> Unit)? = null
): PrefDelegate<T> = io.legado.app.help.config.prefDelegate(
    key = key,
    defaultValue = defaultValue,
    lifecycleOwner = lifecycleOwner,
    sync = sync,
    onValueChange = onValueChange,
)

fun <T> prefStateDelegate(
    key: String,
    defaultValue: T,
    lifecycleOwner: LifecycleOwner? = null,
    sync: Boolean = false,
    onValueChange: ((T) -> Unit)? = null
): PrefStateDelegate<T> = io.legado.app.help.config.prefStateDelegate(
    key = key,
    defaultValue = defaultValue,
    lifecycleOwner = lifecycleOwner,
    sync = sync,
    onValueChange = onValueChange,
)
