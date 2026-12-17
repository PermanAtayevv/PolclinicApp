package com.perman.polyclinicapp.ui.screens.auth

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun loginTab_displaysDefaultFields_andTriggersOnLogin() {
        var capturedEmail = ""
        var capturedPassword = ""

        composeTestRule.setContent {
            MaterialTheme {
                AuthScreen(
                    state = AuthUiState(),
                    onLogin = { email, password ->
                        capturedEmail = email
                        capturedPassword = password
                    },
                    onRegister = { _, _, _, _ -> },
                    onClearError = {}
                )
            }
        }

        composeTestRule.onNodeWithText("PolyclinicApp").assertIsDisplayed()
        composeTestRule.onNodeWithText("ФИО пациента").assertDoesNotExist()

        composeTestRule.onNodeWithText("Электронная почта").performTextInput("patient@polyclinic.by")
        composeTestRule.onNodeWithText("Пароль (от 6 символов)").performTextInput("123456")
        composeTestRule.onNodeWithText("Войти в систему").performClick()

        assertEquals("patient@polyclinic.by", capturedEmail)
        assertEquals("123456", capturedPassword)
    }

    @Test
    fun registerTab_showsExtraFields_clearsError_andTriggersOnRegister() {
        var errorCleared = false
        var registeredName = ""
        var registeredPhone: String? = null
        var registeredEmail = ""
        var registeredPassword = ""

        composeTestRule.setContent {
            MaterialTheme {
                AuthScreen(
                    state = AuthUiState(),
                    onLogin = { _, _ -> },
                    onRegister = { email, password, fullName, phone ->
                        registeredEmail = email
                        registeredPassword = password
                        registeredName = fullName
                        registeredPhone = phone
                    },
                    onClearError = { errorCleared = true }
                )
            }
        }

        // Переключаемся на вкладку «Регистрация»
        composeTestRule.onNodeWithText("Регистрация").performClick()

        assertTrue(errorCleared)
        composeTestRule.onNodeWithText("ФИО пациента").assertIsDisplayed()
        composeTestRule.onNodeWithText("Телефон (необязательно)").assertIsDisplayed()

        composeTestRule.onNodeWithText("ФИО пациента").performTextInput("Иванов Иван Иванович")
        composeTestRule.onNodeWithText("Телефон (необязательно)").performTextInput("+375291112233")
        composeTestRule.onNodeWithText("Электронная почта").performTextInput("new@polyclinic.by")
        composeTestRule.onNodeWithText("Пароль (от 6 символов)").performTextInput("qwerty123")
        composeTestRule.onNodeWithText("Создать аккаунт").performClick()

        assertEquals("Иванов Иван Иванович", registeredName)
        assertEquals("+375291112233", registeredPhone)
        assertEquals("new@polyclinic.by", registeredEmail)
        assertEquals("qwerty123", registeredPassword)
    }

    @Test
    fun errorState_displaysErrorMessage() {
        val errorText = "Неверный логин или пароль"

        composeTestRule.setContent {
            MaterialTheme {
                AuthScreen(
                    state = AuthUiState(errorMessage = errorText),
                    onLogin = { _, _ -> },
                    onRegister = { _, _, _, _ -> },
                    onClearError = {}
                )
            }
        }

        composeTestRule.onNodeWithText(errorText).assertIsDisplayed()
    }

    @Test
    fun loadingState_hidesSubmitButtonText() {
        composeTestRule.setContent {
            MaterialTheme {
                AuthScreen(
                    state = AuthUiState(isLoading = true),
                    onLogin = { _, _ -> },
                    onRegister = { _, _, _, _ -> },
                    onClearError = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Войти в систему").assertDoesNotExist()
    }
}