package com.safecampus.dut

import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.ml.AlertCategorizer
import com.safecampus.dut.ml.AssistantAction
import com.safecampus.dut.ml.IncidentClassifier
import com.safecampus.dut.ml.SafetyAssistant
import com.safecampus.dut.ml.SeverityScorer
import com.safecampus.dut.ml.TextProcessing
import com.safecampus.dut.ml.TrainingData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidentClassifierTest {
    private val classifier = IncidentClassifier()

    @Test fun `classifies unseen reports`() {
        val cases = mapOf(
            "Somebody grabbed my phone out of my hand at the gate and ran" to IncidentCategory.THEFT,
            "There is thick smoke coming out of the lab window" to IncidentCategory.FIRE,
            "A guy keeps following me and sending me sexual messages" to IncidentCategory.HARASSMENT,
            "Student fainted and is not breathing well" to IncidentCategory.MEDICAL,
            "Men are smoking weed and drinking in the corridor" to IncidentCategory.SUBSTANCE,
            "Someone broke all the windows and sprayed graffiti" to IncidentCategory.VANDALISM,
            "Two guys fighting, one punched the other" to IncidentCategory.ASSAULT,
            "Strange man looking into parked cars" to IncidentCategory.SUSPICIOUS,
            "I slipped on the stairs and hurt my ankle" to IncidentCategory.ACCIDENT,
        )
        cases.forEach { (text, expected) -> assertEquals(text, expected, classifier.predict(text)?.category) }
    }

    @Test fun `probabilities are ranked and sum to one`() {
        val p = classifier.predict("my laptop was stolen")!!
        assertEquals(1.0, p.ranked.sumOf { it.second.toDouble() }, 1e-4)
        assertTrue(p.ranked.zipWithNext().all { (a, b) -> a.second >= b.second })
        assertTrue(p.confidence > 0.4f)
    }

    @Test fun `returns nothing for text with no known words`() {
        assertNull(classifier.predict("zzz qqq"))
        assertNull(classifier.predict(""))
    }

    @Test fun `leave-one-out accuracy is at least 70 percent`() {
        val data = TrainingData.examples
        val correct = data.indices.count { i ->
            val model = IncidentClassifier(data.filterIndexed { j, _ -> j != i })
            model.predict(data[i].first)?.category == data[i].second
        }
        val accuracy = correct.toDouble() / data.size
        println("Leave-one-out accuracy: ${"%.1f".format(accuracy * 100)}% ($correct/${data.size})")
        assertTrue("accuracy was $accuracy", accuracy >= 0.70)
    }

    @Test fun tokeniser() {
        assertEquals(listOf("steal", "laptop", "library"), TextProcessing.tokens("I was stealing the laptop in the library!"))
    }
}

class SeverityScorerTest {
    @Test fun levels() {
        assertEquals(Severity.CRITICAL, SeverityScorer.score("A man with a gun at the gate", IncidentCategory.ASSAULT))
        assertEquals(Severity.CRITICAL, SeverityScorer.score("student is unconscious and bleeding", IncidentCategory.MEDICAL))
        assertEquals(Severity.WARNING, SeverityScorer.score("I was punched outside res", IncidentCategory.ASSAULT))
        assertEquals(Severity.INFO, SeverityScorer.score("graffiti on the wall", IncidentCategory.VANDALISM))
    }

    @Test fun `ongoing incidents are escalated`() {
        assertEquals(Severity.CRITICAL, SeverityScorer.score("someone is following me right now", IncidentCategory.HARASSMENT))
    }
}

class SafetyAssistantTest {
    private val assistant = SafetyAssistant()

    @Test fun `emergencies go straight to the panic button`() {
        val r = assistant.reply("help me someone is following me")
        assertTrue(r.urgent)
        assertEquals(AssistantAction.PANIC, r.actions.first())
    }

    @Test fun `finds the right procedure`() {
        assertEquals("lockdown", assistant.reply("what do I do if there is an armed shooter on campus").guide?.id)
        assertEquals("fire", assistant.reply("there is smoke in the building, where is the assembly point").guide?.id)
        assertEquals("theft", assistant.reply("my laptop got stolen in the library").guide?.id)
        assertEquals("loadshedding", assistant.reply("load-shedding tonight, it will be dark").guide?.id)
        assertEquals("mental", assistant.reply("I feel overwhelmed and depressed").guide?.id)
    }

    @Test fun `answers numbers and greetings`() {
        assertTrue(assistant.reply("what is the security number").text.contains("10111"))
        assertTrue(assistant.reply("hi").text.contains("assistant"))
    }

    @Test fun `admits when it does not know`() {
        val r = assistant.reply("what is the capital of France")
        assertNull(r.guide)
        assertTrue(r.text.startsWith("I'm not sure"))
    }
}

class AlertCategorizerTest {
    @Test fun categories() {
        assertEquals(AlertCategory.LOCKDOWN, AlertCategorizer.categorize("Lockdown: armed suspect near library"))
        assertEquals(AlertCategory.WEATHER, AlertCategorizer.categorize("Flooding on Mansfield road after heavy rain"))
        assertEquals(Severity.CRITICAL, AlertCategorizer.severity("Evacuate S-block immediately"))
        assertEquals(Severity.INFO, AlertCategorizer.severity("All clear, situation resolved"))
        assertNotNull(AlertCategorizer.categorize("Protest march at the main gate"))
    }
}
