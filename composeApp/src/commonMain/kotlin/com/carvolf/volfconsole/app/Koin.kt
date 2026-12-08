package com.carvolf.volfconsole.app

import com.carvolf.volfconsole.app.account.AccountViewModel
import com.carvolf.volfconsole.app.signin.BiometricLock
import com.carvolf.volfconsole.app.signin.SignInViewModel
import com.carvolf.volfconsole.app.signin.NoBiometricLock
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.auth.AuthRepository
import com.carvolf.volfconsole.shared.auth.SessionStore
import com.carvolf.volfconsole.app.garages.GarageDetailViewModel
import com.carvolf.volfconsole.app.garages.GaragesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Build facts the screens need. [developerTools] is true only in debug builds: it shows the Design System screen. */
data class AppEnvironment(val developerTools: Boolean = false)

/** Everything the screens need. The platform supplies [ApiConfig], [SessionStore] and [AppEnvironment]. */
fun appModule(
    config: ApiConfig,
    session: SessionStore,
    environment: AppEnvironment = AppEnvironment(),
    biometricLock: BiometricLock = NoBiometricLock,
) = module {
    single { config }
    single { session }
    single { environment }
    single { biometricLock }
    single { ApiClient(get(), get()) }
    single { AuthRepository(get(), get()) }
    viewModelOf(::SignInViewModel)
    viewModelOf(::AccountViewModel)
    viewModelOf(::GaragesViewModel)
    viewModel { (id: String) -> GarageDetailViewModel(get(), id) }
}
