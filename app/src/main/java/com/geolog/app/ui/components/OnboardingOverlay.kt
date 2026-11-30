package com.geolog.app.ui.components

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.geolog.app.data.AppTab
import com.geolog.app.ui.theme.GeoColors
import com.geolog.app.ui.theme.MonoStyle

private enum class GuideAnchor { TOP_RIGHT_CONFIG, MID_FIELDS, BOTTOM_SHUTTER_AND_ARROW, TOP_RIGHT_EXPORT }

private data class WorkflowStep(
    val indexLabel: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val tab: AppTab,
    val anchor: GuideAnchor
)

private val workflowSteps = listOf(
    WorkflowStep(
        indexLabel = "01 / 04 · 创建项目",
        title = "按外业任务建独立项目",
        body = "在「配置」页右上角点「新建项目」，可选内置或自定义保存的模板；再次点击已选项目可就地重命名。",
        icon = Icons.Default.Add,
        tab = AppTab.CONFIG,
        anchor = GuideAnchor.TOP_RIGHT_CONFIG
    ),
    WorkflowStep(
        indexLabel = "02 / 04 · 配置表单",
        title = "自定义字段与实况默认值",
        body = "点「添加字段」或直接点击已有字段编辑；支持 15 类多维表属性，时间、坐标、人员、朝向可设直接记录实况或自定义默认值。",
        icon = Icons.Default.Tune,
        tab = AppTab.CONFIG,
        anchor = GuideAnchor.MID_FIELDS
    ),
    WorkflowStep(
        indexLabel = "03 / 04 · 创建记录",
        title = "拍照即建档，抽屉随时补录",
        body = "支持双指无级变焦与分级图形滑杆（含广角缩小，点倍率还原 1×）；点右上角（横屏左上角）拉出无遮挡记录抽屉边拍边录，点左下计数可快速切项目。",
        icon = Icons.Default.CameraAlt,
        tab = AppTab.CAPTURE,
        anchor = GuideAnchor.BOTTOM_SHUTTER_AND_ARROW
    ),
    WorkflowStep(
        indexLabel = "04 / 04 · 导出数据",
        title = "整理点位并多格式导出",
        body = "在「记录」页点击单条编辑，长按卡片可进入批量编辑与删除；点右上角「导出」可分享 CSV、JSON、GeoJSON、KML 或 ZIP。",
        icon = Icons.Default.Download,
        tab = AppTab.RECORDS,
        anchor = GuideAnchor.TOP_RIGHT_EXPORT
    )
)

@Composable
fun OnboardingOverlay(
    currentTab: AppTab,
    onSwitchTab: (AppTab) -> Unit,
    onFinish: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val openedAtMs = remember { SystemClock.elapsedRealtime() }
    val step = workflowSteps[stepIndex]

    fun safeFinish() {
        // Guard against stray touch bounce during initial 250ms entry
        if (SystemClock.elapsedRealtime() - openedAtMs < 250L) return
        onFinish()
    }

    BackHandler {
        safeFinish()
    }

    LaunchedEffect(stepIndex) {
        if (currentTab != step.tab) {
            onSwitchTab(step.tab)
        }
    }

    // Consume all background touches across the ENTIRE screen BEFORE safe-area padding
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
            .background(Color(0xB80B0D11))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        when (step.anchor) {
            GuideAnchor.TOP_RIGHT_CONFIG -> {
                BeaconRing(modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 20.dp))
            }
            GuideAnchor.MID_FIELDS -> {
                BeaconRing(modifier = Modifier.align(Alignment.TopEnd).padding(top = 152.dp, end = 20.dp))
            }
            GuideAnchor.BOTTOM_SHUTTER_AND_ARROW -> {
                BeaconRing(modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 12.dp))
                BeaconRing(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp))
            }
            GuideAnchor.TOP_RIGHT_EXPORT -> {
                BeaconRing(modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 24.dp))
            }
        }

        Surface(
            color = Color(0xFF14171E),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 22.dp)
                .widthIn(max = 380.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = step.indexLabel,
                        style = MonoStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GeoColors.Accent
                        )
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "跳过",
                        fontSize = 12.sp,
                        color = Color(0xFF9AA1AE),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { safeFinish() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(GeoColors.Accent.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = step.icon,
                            contentDescription = null,
                            tint = GeoColors.Accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = step.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = step.body,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = Color(0xFFC8CDD6)
                )

                Spacer(Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        workflowSteps.indices.forEach { i ->
                            Box(
                                modifier = Modifier
                                    .width(if (i == stepIndex) 18.dp else 6.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (i == stepIndex) GeoColors.Accent
                                        else Color.White.copy(alpha = 0.22f)
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    if (stepIndex > 0) {
                        TextButton(onClick = { stepIndex -= 1 }) {
                            Text("上一步", fontSize = 12.sp, color = Color(0xFFB5BBC6))
                        }
                    }

                    Button(
                        onClick = {
                            if (stepIndex < workflowSteps.lastIndex) {
                                stepIndex += 1
                            } else {
                                safeFinish()
                            }
                        },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent)
                    ) {
                        Text(
                            text = if (stepIndex < workflowSteps.lastIndex) "下一步" else "开始使用",
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BeaconRing(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(GeoColors.Accent.copy(alpha = 0.24f))
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(GeoColors.Accent)
        )
    }
}
