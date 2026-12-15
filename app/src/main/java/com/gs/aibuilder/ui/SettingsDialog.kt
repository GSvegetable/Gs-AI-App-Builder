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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gs.aibuilder.core.llm.LlmProvider
import com.gs.aibuilder.core.llm.LlmSettings
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Sage
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

/**
 * 模型接入设置。key 只存在这台手机上，不进代码库也不进安装包。
 * 顶部两个来源可以直接切：DeepSeek / 本地模型。
 */
@Composable
fun SettingsDialog(
    connected: Boolean,
    provider: LlmProvider,
    apiKey: String,
    baseUrl: String,
    model: String,
    thinking: Boolean,
    onDismiss: () -> Unit,
    onSave: (provider: LlmProvider, key: String, base: String, model: String, thinking: Boolean) -> Unit
) {
    var picked by remember { mutableStateOf(provider) }
    var key by remember { mutableStateOf(apiKey) }
    var base by remember { mutableStateOf(baseUrl) }
    var modelText by remember { mutableStateOf(model) }
    var deepThink by remember { mutableStateOf(thinking) }

    // 切来源时把那一路已存的值带出来
    fun loadProvider(p: LlmProvider) {
        picked = p
        key = when (p) {
            LlmProvider.DEEPSEEK -> apiKey
            LlmProvider.LOCAL -> "local"
        }
        base = p.defaultBase
        modelText = p.defaultModel
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Panel, RoundedCornerShape(16.dp))
                .border(1.dp, Hair, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column {
                Kicker(if (connected) "已连接模型" else "还没接模型", color = if (connected) Sage else TextFaint)
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    "模型接入",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = Text
                )
                Spacer(Modifier.height(4.dp))
                androidx.compose.material3.Text(
                    "key 只存在这台手机上，不会上传到任何地方，也不会打进安装包。",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = TextFaint
                )
                Spacer(Modifier.height(14.dp))

                // 来源切换
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LlmProvider.values().forEach { p ->
                        ProviderChip(
                            label = p.label,
                            active = picked == p,
                            onClick = { loadProvider(p) }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))

                Field("API Key", key, { key = it }, placeholder = if (picked.local) "local" else "sk-…")
                Spacer(Modifier.height(10.dp))
                Field("接口地址", base, { base = it }, placeholder = picked.defaultBase)
                Spacer(Modifier.height(10.dp))
                Field("模型名", modelText, { modelText = it }, placeholder = picked.defaultModel)

                if (picked.local) {
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.material3.Text(
                        "本地模型走 Ollama 的 OpenAI 兼容端点，程序会自动补 /v1。" +
                            "手机上的 127.0.0.1 指手机自己；真机调试请用 adb reverse tcp:11434 tcp:11434。",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = TextFaint
                    )
                } else {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(18.dp)
                                .background(if (deepThink) Accent else PanelHi, RoundedCornerShape(6.dp))
                                .border(1.dp, if (deepThink) Accent else Hair, RoundedCornerShape(6.dp))
                                .clickable { deepThink = !deepThink },
                            contentAlignment = Alignment.Center
                        ) {
                            if (deepThink) {
                                androidx.compose.material3.Text(
                                    "✓",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    color = InkDeep
                                )
                            }
                        }
                        Spacer(Modifier.size(9.dp))
                        androidx.compose.material3.Text(
                            "打开深度思考（更慢更贵，有时正文会变空）",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = TextDim
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .background(PanelHi, RoundedCornerShape(10.dp))
                            .border(1.dp, Hair, RoundedCornerShape(10.dp))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "取消",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = TextDim
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .background(Accent, RoundedCornerShape(10.dp))
                            .clickable { onSave(picked, key, base, modelText, deepThink) },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "保存",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = InkDeep
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .background(if (active) AccentSoft else PanelHi, RoundedCornerShape(10.dp))
            .border(1.dp, if (active) Accent else Hair, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        androidx.compose.material3.Text(
            label,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = if (active) Accent else TextDim
        )
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, placeholder: String) {
    Column {
        Kicker(label, color = TextFaint)
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .background(PanelHi, RoundedCornerShape(10.dp))
                .border(1.dp, Hair, RoundedCornerShape(10.dp))
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty()) {
                androidx.compose.material3.Text(
                    placeholder,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = TextFaint
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = TextStyle(
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    color = Text
                ),
                modifier = Modifier.fillMaxWidth(),
                cursorBrush = SolidColor(TextDim)
            )
        }
    }
}
