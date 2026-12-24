package com.carvolf.volfconsole.app

import com.carvolf.volfconsole.app.account.AccountViewModel
import com.carvolf.volfconsole.app.signin.BiometricLock
import com.carvolf.volfconsole.app.signin.SignInViewModel
import com.carvolf.volfconsole.app.signin.NoBiometricLock
import com.carvolf.volfconsole.app.signin.NoTrustedDevice
import com.carvolf.volfconsole.app.signin.TrustedDevice
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiConfig
import com.carvolf.volfconsole.shared.auth.AuthRepository
import com.carvolf.volfconsole.shared.auth.FingerprintKey
import com.carvolf.volfconsole.shared.auth.FingerprintSignIn
import com.carvolf.volfconsole.shared.auth.NoFingerprintKey
import com.carvolf.volfconsole.shared.auth.SessionStore
import com.carvolf.volfconsole.app.approvals.ApprovalsViewModel
import com.carvolf.volfconsole.app.branding.BrandingViewModel
import com.carvolf.volfconsole.app.features.FeaturesViewModel
import com.carvolf.volfconsole.app.features.GarageFeaturesViewModel
import com.carvolf.volfconsole.app.master.MasterList
import com.carvolf.volfconsole.app.master.MasterListViewModel
import com.carvolf.volfconsole.app.master.ServicesMasterViewModel
import com.carvolf.volfconsole.app.plans.PlansViewModel
import com.carvolf.volfconsole.app.users.UsersViewModel
import com.carvolf.volfconsole.app.garages.GarageDetailViewModel
import com.carvolf.volfconsole.app.garages.GaragesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import com.carvolf.volfconsole.shared.settings.InMemoryThemeSetting
import com.carvolf.volfconsole.shared.settings.ThemeSetting

/**
 * Build facts the screens need. [developerTools] is true only in debug builds: it offers Explore Demo on sign-in.
 * [version] is the platform's version name, shown in Account → About; blank when the platform doesn't give one.
 */
data class AppEnvironment(val developerTools: Boolean = false, val version: String = "")

/** Everything the screens need. The platform supplies [ApiConfig], [SessionStore] and [AppEnvironment], and saves [ThemeSetting]. */
fun appModule(
    config: ApiConfig,
    session: SessionStore,
    environment: AppEnvironment = AppEnvironment(),
    biometricLock: BiometricLock = NoBiometricLock,
    trustedDevice: TrustedDevice = NoTrustedDevice,
    themeSetting: ThemeSetting = InMemoryThemeSetting(),
    fingerprintKey: FingerprintKey = NoFingerprintKey,
) = module {
    single { config }
    single { session }
    single { environment }
    single { biometricLock }
    single { trustedDevice }
    single { themeSetting }
    single { ApiClient(get(), get()) }
    single { AuthRepository(get(), get()) }
    single { FingerprintSignIn(get(), get(), fingerprintKey) }
    viewModelOf(::SignInViewModel)
    viewModelOf(::AccountViewModel)
    viewModelOf(::GaragesViewModel)
    viewModelOf(::ApprovalsViewModel)
    viewModelOf(::PlansViewModel)
    viewModel { (list: MasterList) -> MasterListViewModel(get(), list) }
    viewModelOf(::ServicesMasterViewModel)
    viewModelOf(::FeaturesViewModel)
    viewModel { (id: String) -> GarageFeaturesViewModel(get(), id) }
    viewModelOf(::UsersViewModel)
    viewModelOf(::BrandingViewModel)
    viewModel { (id: String) -> GarageDetailViewModel(get(), id) }
}
