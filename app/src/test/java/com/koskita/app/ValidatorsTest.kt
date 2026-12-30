package com.koskita.app

import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.utils.Formatters
import com.koskita.app.utils.SurveyRules
import com.koskita.app.utils.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ValidatorsTest {

    @Test fun email() {
        assertNull(Validators.email("mahasiswa@koskita.id"))
        assertNotNull(Validators.email("bukan-email"))
        assertNotNull(Validators.email(""))
    }

    @Test fun phone() {
        assertNull(Validators.phone("081234567890"))
        assertNull(Validators.phone("+6281234567890"))
        assertNotNull(Validators.phone("12345"))
    }

    @Test fun passwordRequiresLettersAndDigits() {
        assertNull(Validators.password("rahasia123"))
        assertNotNull(Validators.password("pendek1"))
        assertNotNull(Validators.password("hanyahuruf"))
        assertNotNull(Validators.password("12345678"))
    }

    @Test fun rooms() {
        assertNull(Validators.rooms("10", "3"))
        assertNotNull(Validators.rooms("3", "10"))
        assertNotNull(Validators.rooms("0", "0"))
    }

    @Test fun idNumberMustBe16Digits() {
        assertNull(Validators.idNumber("3273010101010001"))
        assertNotNull(Validators.idNumber("12345"))
    }

    @Test fun surveyDateMustBeInFuture() {
        val today = LocalDate.of(2026, 11, 20)
        assertNotNull(SurveyRules.validateDate("2026-11-20", today))
        assertNull(SurveyRules.validateDate("2026-11-21", today))
        assertNotNull(SurveyRules.validateDate("2027-01-30", today))
    }

    @Test fun surveyTransitions() {
        assertTrue(SurveyRules.canTransition(SurveyStatus.PENDING, SurveyStatus.ACCEPTED))
        assertTrue(SurveyRules.canTransition(SurveyStatus.ACCEPTED, SurveyStatus.COMPLETED))
        assertFalse(SurveyRules.canTransition(SurveyStatus.PENDING, SurveyStatus.COMPLETED))
        assertFalse(SurveyRules.canTransition(SurveyStatus.COMPLETED, SurveyStatus.PENDING))
    }

    @Test fun maskName() {
        assertEquals("Yossa Y.", Formatters.maskName("Yossa Yudhistira Maulanda"))
        assertEquals("Rina", Formatters.maskName("Rina"))
    }
}
