package com.npu.ibojevplanner

import android.app.Application
import com.npu.ibojevplanner.domain.RuleBasedParser
import com.npu.ibojevplanner.domain.NliClassifier
import com.npu.ibojevplanner.domain.NliPlannerAnalyzer
import com.npu.ibojevplanner.domain.PlannerAnalyzer
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

class PlannerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@PlannerApplication)
            modules(module {
                single { RuleBasedParser() }
                single<NliClassifier> { LocalNliClassifier(androidContext()) }
                single { PlannerSettings(androidContext()) }
                single<PlannerAnalyzer> { NliPlannerAnalyzer(get(), get(), { get<PlannerSettings>().read() }) }
            })
        }
    }
}
