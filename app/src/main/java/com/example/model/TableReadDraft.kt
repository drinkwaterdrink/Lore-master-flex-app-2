package com.example.model

import java.util.UUID

enum class TableReadQuestion(val prompt: String, val label: String) {
    NAME("What should this character be called?", "Name"),
    ROLE("What role do they play in this world?", "Role"),
    DESCRIPTION("What should someone notice when they meet this character?", "Description"),
    PERSONALITY("What do they want, and how do they act under pressure?", "Personality"),
    SCENARIO("Where and under what circumstances does the scene begin?", "Scenario"),
    GREETING("How does the character open the conversation?", "First message"),
    VOICE("What does their voice sound like? You can include an example line.", "Voice"),
    AGENDA("What do they want to keep private?", "Hidden agenda")
}

data class TableReadDraft(
    val id: String = UUID.randomUUID().toString(),
    val answers: Map<TableReadQuestion, String> = emptyMap()
) {
    fun toCard(): CharacterCardV2? {
        val name = answers[TableReadQuestion.NAME]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return CharacterCardV2(
            id = id,
            name = name,
            roleTitle = answers[TableReadQuestion.ROLE].orEmpty(),
            description = answers[TableReadQuestion.DESCRIPTION].orEmpty(),
            personality = answers[TableReadQuestion.PERSONALITY].orEmpty(),
            scenario = answers[TableReadQuestion.SCENARIO].orEmpty(),
            firstMes = answers[TableReadQuestion.GREETING].orEmpty(),
            voiceCadence = answers[TableReadQuestion.VOICE].orEmpty(),
            hiddenAgenda = answers[TableReadQuestion.AGENDA].orEmpty()
        )
    }
}
