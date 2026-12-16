package com.chefos.app

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.chefos.app.ui.components.Field
import com.chefos.app.ui.components.FormDialog
import com.chefos.app.ui.components.Picker
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DialogDiagTest {
    @get:Rule val compose = createComposeRule()

    private fun check(content: @Composable () -> Unit) {
        compose.setContent(content)
        compose.onNodeWithText("marker").assertExists()
    }

    @Test fun plainDialog() = check { AlertDialog(onDismissRequest = {}, confirmButton = {}, text = { Text("marker") }) }

    @Test fun dialogField() = check { FormDialog("marker", {}, {}) { Field("", {}, "label") } }

    @Test fun dialogPicker() = check { FormDialog("marker", {}, {}) { Picker("label", listOf("a"), "a", { it }) {} } }

    @Test fun screenPicker() = check {
        androidx.compose.foundation.layout.Column {
            Text("marker")
            Picker("label", listOf("a"), "a", { it }) {}
        }
    }
}
