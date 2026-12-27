package com.example.data

import kotlinx.coroutines.flow.Flow

class FeuRepository(private val dao: FeuDao) {
    val customCommands: Flow<List<CustomCommandEntity>> = dao.observeCustomCommands()
    val commandLogs: Flow<List<CommandLogEntity>> = dao.observeLogs()

    suspend fun seedDefaultsIfEmpty() {
        if (dao.countCommands() > 0) return
        val defaults = listOf(
            CustomCommandEntity(
                triggerPhrase = "সালাম দাও",
                actionType = CommandActionType.REPLY,
                replyText = "আসসালামু আলাইকুম বস! আমি ফেউ, বলুন আজ কী দুষ্টুমি আর কাজের হেল্প করবো?"
            ),
            CustomCommandEntity(
                triggerPhrase = "আমার বস কে",
                actionType = CommandActionType.REPLY,
                replyText = "জিএমসি মিজান ভাই আমাকে তৈরী করছে! উনিই আমার আসল বস।"
            ),
            CustomCommandEntity(
                triggerPhrase = "টর্চ জ্বালাও",
                actionType = CommandActionType.FLASHLIGHT_ON,
                replyText = "টর্চ জ্বালিয়ে দিলাম বস, এখন সব ঝকঝকে!"
            ),
            CustomCommandEntity(
                triggerPhrase = "টর্চ বন্ধ",
                actionType = CommandActionType.FLASHLIGHT_OFF,
                replyText = "টর্চ বন্ধ করে দিলাম বস।"
            ),
            CustomCommandEntity(
                triggerPhrase = "ভলিউম বাড়াও",
                actionType = CommandActionType.VOLUME_UP,
                replyText = "সাউন্ড একটু বাড়িয়ে দিলাম বস, এখন জমে যাবে!"
            ),
            CustomCommandEntity(
                triggerPhrase = "কয়টা বাজে",
                actionType = CommandActionType.TIME,
                replyText = "এখনই সময় জানিয়ে দিচ্ছি বস।"
            ),
            CustomCommandEntity(
                triggerPhrase = "ব্যাটারি কত",
                actionType = CommandActionType.BATTERY,
                replyText = "ব্যাটারি চেক করে বলছি বস।"
            ),
            CustomCommandEntity(
                triggerPhrase = "ইউটিউব খোলো",
                actionType = CommandActionType.OPEN_APP,
                actionTarget = "youtube",
                replyText = "চললাম ইউটিউবের ভেতরে! আমি এখনই ঢুকে পড়ছি।"
            )
        )
        dao.insertCommands(defaults)
    }

    suspend fun getEnabledCommands(): List<CustomCommandEntity> = dao.getEnabledCommands()

    suspend fun addCommand(command: CustomCommandEntity) = dao.insertCommand(command)

    suspend fun toggleCommand(command: CustomCommandEntity) =
        dao.updateCommand(command.copy(isEnabled = !command.isEnabled))

    suspend fun deleteCommand(command: CustomCommandEntity) = dao.deleteCommand(command)

    suspend fun addLog(
        userInput: String,
        assistantReply: String,
        source: String,
        actionLabel: String = ""
    ) {
        dao.insertLog(
            CommandLogEntity(
                userInput = userInput,
                assistantReply = assistantReply,
                source = source,
                actionLabel = actionLabel
            )
        )
    }

    suspend fun clearLogs() = dao.clearLogs()
}
