package com.gs.aibuilder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gs.aibuilder.core.llm.LlmSettings
import com.gs.aibuilder.ui.theme.Cream
import com.gs.aibuilder.ui.theme.CreamHi
import com.gs.aibuilder.ui.theme.Dim
import com.gs.aibuilder.ui.theme.Gold
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Moss
import com.gs.aibuilder.ui.theme.PixelSurface
import com.gs.aibuilder.ui.theme.Sand

@Composable
fun SettingsDialog(
    connected: Boolean,
    onDismiss: () -> Unit,
    onSave: (key: String, base: String, model: String, thinking: Boolean) -> Unit
) {
    var key by remember { mutableStateOf("") }
    var base by remember { mutableStateOf(LlmSettings.DEFAULT_BASE) }
    var model by remember { mutableStateOf(LlmSettings.DEFAULT_MODEL) }
    var thinking by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        PixelSurface(Modifier.fillMaxWidth(), bg = CreamHi) {
            Column(Modifier.padding(16.dp)) {
                Kicker(if (connected) "已连接模型" else "还没接模型", color = if (connected) Moss else Dim)
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    "模型接入",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = Ink
                )
                Spacer(Modifier.height(4.dp))
                androidx.compose.material3.Text(
                    "key 只存在这台手机上，不会上传到任何地方，也不会打进安装包。",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Dim
                )
                Spacer(Modifier.height(12.dp))

                Field("API Key", key, { key = it }, placeholder = "sk-…")
                Spacer(Modifier.height(8.dp))
                Field("接口地址", base, { base = it }, placeholder = LlmSettings.DEFAULT_BASE)
                Spacer(Modifier.height(10.dp))

                Kicker("模型", color = Dim)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "deepseek-flash" to "快",
                        "deepseek-v4-pro" to "更聪明"
                    ).forEach { (id, tip) ->
                        val active = model == id
                        Box(
                            Modifier
                                .background(if (active) Gold else Sand)
                                .border(3.dp, Ink, RoundedCornerShape(3.dp))
                                .clickable { model = id }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            androidx.compose.material3.Text(
                                id + " · " + tip,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = Ink
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .background(if (thinking) Gold else Cream)
                            .border(3.dp, Ink, RoundedCornerShape(2.dp))
                            .clickable { thinking = !thinking },
                        contentAlignment = Alignment.Center
                    ) {
                        if (thinking) {
                            androidx.compose.material3.Text(
                                "✓",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = Ink
                            )
                        }
                    }
                    Spacer(Modifier.size(8.dp))
                    androidx.compose.material3.Text(
                        "打开深度思考（更慢更贵，有时正文会变空）",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = Dim
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .background(Sand)
                            .border(3.dp, Ink, RoundedCornerShape(3.dp))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "取消",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = Ink
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .background(Gold)
                            .border(3.dp, Ink, RoundedCornerShape(3.dp))
                            .clickable { onSave(key, base, model, thinking) },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "保存",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = Ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, placeholder: String) {
    Column {
        Kicker(label, color = Dim)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .background(Cream)
                .border(3.dp, Ink, RoundedCornerShape(3.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty()) {
                androidx.compose.material3.Text(
                    placeholder,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Dim
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = Ink
                ),
                modifier = Modifier.fillMaxWidth(),
                cursorBrush = SolidColor(Ink)
            )
        }
    }
}