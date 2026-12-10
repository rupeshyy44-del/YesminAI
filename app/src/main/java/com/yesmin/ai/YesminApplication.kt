package com.yesmin.ai

import android.app.Application
import com.yesmin.ai.data.local.SecurityManager
import com.yesmin.ai.data.local.YesminDatabase
import com.yesmin.ai.data.remote.GeminiRepository
import com.yesmin.ai.domain.ActionExecutor
import com.yesmin.ai.service.VoiceEngine

class YesminApplication : Application() {
    lateinit var securityManager: SecurityManager
    lateinit var database: YesminDatabase
    lateinit var geminiRepository: GeminiRepository
    lateinit var actionExecutor: ActionExecutor
    lateinit var voiceEngine: VoiceEngine

    override fun onCreate() {
        super.onCreate()
        securityManager = SecurityManager(this)
        database = YesminDatabase.getInstance(this)
        geminiRepository = GeminiRepository(securityManager)
        actionExecutor = ActionExecutor(this)
        voiceEngine = VoiceEngine(this, securityManager)
    }

    override fun onTerminate() {
        super.onTerminate()
        voiceEngine.shutdown()
    }
}
