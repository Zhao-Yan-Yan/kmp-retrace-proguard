package com.compose.reproguard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.awtClipboard
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.reproguard.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import java.awt.FileDialog
import java.awt.Frame
import java.awt.datatransfer.StringSelection
import java.io.File

@OptIn(ExperimentalComposeUiApi::class)
@Composable
@Preview
fun App() {
    AppTheme {
        val clip = LocalClipboard.current
        val scope = rememberCoroutineScope()
        var selectedFilePath by remember { mutableStateOf<String?>(null) }
        var errorStack by remember { mutableStateOf("") }
        var retraceResult by remember { mutableStateOf("") }
        val options = listOf("R8", "旧版")
        var selectedOption by remember { mutableStateOf(options[0]) }
        var isCopy by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                options.forEach { option ->
                    RadioButton(
                        selected = (option == selectedOption),
                        onClick = { selectedOption = option }
                    )
                    Text(
                        text = option,
                        modifier = Modifier.clickable { selectedOption = option }
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Button(onClick = {
                    selectedFilePath = pickFile()
                }) {
                    Text(
                        text = "选择Mapping文件"
                    )
                }
                selectedFilePath?.let {
                    Text(
                        text = "已选择: $it",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
                    .weight(1f)
                    .padding(top = 12.dp),
            ) {
                Card(
                    modifier = Modifier.weight(1f)
                        .verticalScroll(rememberScrollState())

                ) {
                    TextField(
                        value = errorStack,
                        onValueChange = { errorStack = it },
                        modifier = Modifier
                            .fillMaxSize(),
                    )
                }
                Card(
                    modifier = Modifier.weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = if (isCopy) "已复制" else "复制",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 8.dp, end = 12.dp)
                            .clickable(interactionSource = null, indication = null) {
                                clip.awtClipboard?.setContents(StringSelection(retraceResult), null)
                                scope.launch {
                                    isCopy = true
                                    delay(1000)
                                    isCopy = false
                                }
                            }
                    )
                    SelectionContainer {
                        Text(
                            text = retraceResult,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                        )
                    }
                }
            }
            Button(
                onClick = {
                    val tempFile = createTempFileWithContent("log_", errorStack)
                    val homeDir = System.getProperty("user.home")
                    retraceResult = if (selectedOption == "R8") {
                        runCommand(
                            "$homeDir/Library/Android/sdk/cmdline-tools/latest/bin/retrace $selectedFilePath $tempFile"
                        )
                    } else {
                        runCommand(
                            "$homeDir/Library/Android/sdk/tools/proguard/bin/retrace.sh  $selectedFilePath $tempFile"
                        )
                    }
                }
            ) {
                Text("ReTrace!")
            }
        }
    }
}

fun pickFile(): String? {
    val dialog = FileDialog(null as Frame?, "选择文件", FileDialog.LOAD)
    dialog.isVisible = true
    return if (dialog.file != null) {
        "${dialog.directory}${dialog.file}"
    } else {
        null
    }
}

fun createTempFileWithContent(fileNamePrefix: String = "temp", content: String): File {
    // 创建临时文件（会自动加随机后缀）
    val tempFile = File.createTempFile(fileNamePrefix, ".txt")
    // 写入内容
    tempFile.writeText(content)
    println("临时文件路径: ${tempFile.absolutePath}")
    // 退出时删除（可选）
    tempFile.deleteOnExit()
    return tempFile
}

fun runCommand(command: String): String {
    val process = Runtime.getRuntime().exec(command)
    val output = process.inputStream.bufferedReader().readText()
    val error = process.errorStream.bufferedReader().readText()
    val exitCode = process.waitFor()
    return if (exitCode == 0) {
        output
    } else {
        "错误 ($exitCode): $error"
    }
}
