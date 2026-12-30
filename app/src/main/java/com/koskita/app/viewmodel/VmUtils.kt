package com.koskita.app.viewmodel

import com.koskita.app.data.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

fun <T> Flow<T>.stateInVm(scope: CoroutineScope, initial: T): StateFlow<T> =
    stateIn(scope, SharingStarted.WhileSubscribed(5_000), initial)

/** Flow yang bergantung pada pengguna yang sedang login. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> Flow<User?>.forUser(default: T, block: (User) -> Flow<T>): Flow<T> =
    flatMapLatest { user -> if (user == null) flowOf(default) else block(user) }
