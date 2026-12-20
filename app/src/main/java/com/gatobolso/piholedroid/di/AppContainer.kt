package com.gatobolso.piholedroid.di

import android.content.Context
import com.gatobolso.piholedroid.core.security.AndroidKeystoreCryptoManager
import com.gatobolso.piholedroid.data.local.InstancesDataStore
import com.gatobolso.piholedroid.data.remote.PiHoleHttpClientFactory
import com.gatobolso.piholedroid.data.remote.PiHoleSessionManager
import com.gatobolso.piholedroid.data.repository.PiHoleDashboardRepository
import com.gatobolso.piholedroid.data.repository.PiHoleInstancesRepository
import com.gatobolso.piholedroid.data.repository.PiHoleListsRepository
import com.gatobolso.piholedroid.data.repository.PiHoleQueriesRepository
import com.gatobolso.piholedroid.data.repository.PiHoleSystemRepository
import com.gatobolso.piholedroid.domain.repository.DashboardRepository
import com.gatobolso.piholedroid.domain.repository.InstancesRepository
import com.gatobolso.piholedroid.domain.repository.ListsRepository
import com.gatobolso.piholedroid.domain.repository.QueriesRepository
import com.gatobolso.piholedroid.domain.repository.SystemRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val cryptoProvider by lazy { AndroidKeystoreCryptoManager() }
    private val instancesDataStore by lazy { InstancesDataStore(appContext, cryptoProvider) }
    private val httpClientFactory by lazy { PiHoleHttpClientFactory() }
    private val sessionManager by lazy { PiHoleSessionManager(httpClientFactory) }

    val instancesRepository: InstancesRepository by lazy {
        PiHoleInstancesRepository(
            dataStore = instancesDataStore,
            clientFactory = httpClientFactory,
            sessionManager = sessionManager
        )
    }

    val dashboardRepository: DashboardRepository by lazy {
        PiHoleDashboardRepository(
            dataStore = instancesDataStore,
            clientFactory = httpClientFactory,
            sessionManager = sessionManager
        )
    }

    val queriesRepository: QueriesRepository by lazy {
        PiHoleQueriesRepository(
            dataStore = instancesDataStore,
            sessionManager = sessionManager
        )
    }

    val listsRepository: ListsRepository by lazy {
        PiHoleListsRepository(
            dataStore = instancesDataStore,
            clientFactory = httpClientFactory,
            sessionManager = sessionManager
        )
    }

    val systemRepository: SystemRepository by lazy {
        PiHoleSystemRepository(
            dataStore = instancesDataStore,
            clientFactory = httpClientFactory,
            sessionManager = sessionManager
        )
    }
}
