// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.tanzir71.khela.contracts.PadManager
import io.github.tanzir71.khela.data.input.PadRumbleSink
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class InputBindingsModule {

    @Binds
    @Singleton
    abstract fun bindPadManager(impl: AndroidPadManager): PadManager

    @Binds
    @Singleton
    abstract fun bindPadRumbleSink(impl: AndroidPadManager): PadRumbleSink
}
