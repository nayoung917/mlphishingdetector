package com.example.maliciousurldetector

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.maliciousurldetector.util.Notifications
import com.example.maliciousurldetector.util.Settings
import com.example.maliciousurldetector.util.Whitelist
import com.example.maliciousurldetector.data.remote.RetrofitClient
import com.example.maliciousurldetector.data.remote.PredictReq
import com.example.maliciousurldetector.data.remote.PredictRes
import com.example.maliciousurldetector.util.DetectionHistory

class MainActivity : ComponentActivity() {

    private val requestPermissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { /* 필요하면 결과 처리 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        //알림 채널 생성
        Notifications.ensureChannel(this)

        ensurePermissions()

        setContent {
            MaterialTheme {
                MainDashboardScreen()
            }
        }
    }

    private fun ensurePermissions() {
        val perms = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val needRequest = perms.any {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needRequest) {
            requestPermissionsLauncher.launch(perms.toTypedArray())
        }
    }
}


//UI
@Composable
fun MainDashboardScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 자동 검사 ON/OFF 상태
    var enabled by remember {
        mutableStateOf(Settings.isEnabled(context))
    }

    // 화이트리스트 입력, 목록 상태
    var hostInput by remember { mutableStateOf("") }
    var whitelist by remember {
        mutableStateOf(Whitelist.get(context).toList())
    }

    // 서버 테스트 텍스트
    var testResultText by remember {
        mutableStateOf("서버 상태를 테스트할 수 있습니다.")
    }

    // 최근 탐지 내역
    var history by remember {
        mutableStateOf(DetectionHistory.getAll(context))
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 상단 타이틀 + 설명
            Text(
                text = "문자 피싱 탐지",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "수신되는 문자 메시지의 URL을 자동으로 분석해 피싱 여부를 알려주는 앱입니다.",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(24.dp))

            //자동 검사 ON/OFF
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (enabled) "보호 기능: 켜짐" else "보호 기능: 꺼짐",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (enabled)
                                "문자 수신 시 URL을 자동으로 분석합니다."
                            else
                                "문자 내용은 분석하지 않고 저장만 합니다.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Switch(
                        checked = enabled,
                        onCheckedChange = { isOn ->
                            enabled = isOn
                            Settings.setEnabled(context, isOn)
                        }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            //화이트리스트 관리
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "화이트리스트",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "분석에서 제외할 도메인이나 URL을 등록할 수 있습니다.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text("도메인 또는 URL 입력 (예: wikipedia.org)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))

                    Row {
                        Button(
                            onClick = {
                                if (hostInput.isNotBlank()) {
                                    Whitelist.add(context, hostInput)
                                    hostInput = ""
                                    whitelist = Whitelist.get(context).toList()
                                }
                            }
                        ) {
                            Text("추가")
                        }

                        Spacer(Modifier.width(12.dp))

                        Button(
                            onClick = {
                                if (hostInput.isNotBlank()) {
                                    Whitelist.remove(context, hostInput)
                                    hostInput = ""
                                    whitelist = Whitelist.get(context).toList()
                                }
                            }
                        ) {
                            Text("삭제")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "현재 목록: " +
                                if (whitelist.isEmpty()) "(비어있음)" else whitelist.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            //서버 연동 테스트
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "서버 연동 테스트",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "테스트 버튼을 눌러 머신러닝 서버와의 통신 상태를 확인할 수 있습니다.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            testResultText = "분석 중…"
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        RetrofitClient.api.predict(
                                            PredictReq("https://www.naver.com")
                                        )
                                    }
                                }.onSuccess { res: PredictRes ->
                                    val label =
                                        if (res.prediction == "phishing") "의심" else "안전"
                                    val conf = res.confidence
                                        ?.let { " • 신뢰도 ${(it * 100).toInt()}%" }
                                        ?: ""
                                    testResultText = "$label$conf"
                                }.onFailure { e ->
                                    testResultText = "네트워크 오류: ${e.message}"
                                }
                            }
                        }
                    ) {
                        Text("서버 호출 테스트")
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = testResultText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            //최근 탐지 내역 섹션
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "최근 탐지 내역",
                    style = MaterialTheme.typography.titleMedium
                )

                Row {
                    TextButton(
                        onClick = {
                            // 저장된 내역 다시 읽어오기
                            history = DetectionHistory.getAll(context)
                        }
                    ) {
                        Text("새로고침")
                    }

                    Spacer(Modifier.width(4.dp))

                    TextButton(
                        onClick = {
                            // 저장된 내역 삭제 + 화면에서도 바로 반영
                            DetectionHistory.clear(context)
                            history = emptyList()
                        }
                    ) {
                        Text("내역 지우기")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (history.isEmpty()) {
                Text(
                    text = "아직 탐지된 URL이 없습니다.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    items(history) { item ->
                        DetectionHistoryRow(item = item)
                        Divider()
                    }
                }
            }
        }
    }
}
@Composable
fun DetectionHistoryRow(item: DetectionHistory.Item) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {

        val labelText = item.label

        Text(
            text = labelText,
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = item.url,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )

        val formatted = java.text.SimpleDateFormat(
            "yyyy-MM-dd HH:mm",
            java.util.Locale.getDefault()
        ).format(java.util.Date(item.time))

        Text(
            text = formatted,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
