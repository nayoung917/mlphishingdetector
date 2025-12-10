package com.example.maliciousurldetector.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Telephony
import android.telephony.SmsMessage
import android.util.Log
import com.example.maliciousurldetector.util.Notifier
import com.example.maliciousurldetector.domain.UrlExtractor
import com.example.maliciousurldetector.domain.RiskScorer
import com.example.maliciousurldetector.util.DetectionHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!com.example.maliciousurldetector.util.Settings.isEnabled(context)) return

        if (Telephony.Sms.Intents.SMS_RECEIVED_ACTION != intent.action) return

        val bundle: Bundle? = intent.extras
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val sb = StringBuilder()
        for (msg in msgs) {
            sb.append(msg.displayMessageBody)
            sb.append('\n')
        }
        val body = sb.toString().trim()
        Log.d("SmsReceiver", "SMS body=$body")
        Log.d("SmsReceiver","onReceive 호출됨, body=$body")

        // URL 추출
        val urls = com.example.maliciousurldetector.domain.UrlExtractor.extract(body)
        val filtered = urls.filterNot { com.example.maliciousurldetector.util.Whitelist.contains(context, it) }
        Log.d("SmsReceiver","추출된 URL: $urls, 화이트리스트 제외 후: $filtered")
        if (filtered.isEmpty()) return  // 전부 화이트리스트면 알림 X

        for (u in filtered) {
            callMlAndNotify(context, u)
            }
        }
    private fun callMlAndNotify(context: Context, url: String) {
        //오류날 때 로그 확인 용
        //Log.d("SmsReceiver","callMlAndNotify 호출, url=$url")
        val request = com.example.maliciousurldetector.data.remote.PredictReq(text = url)

        // 백그라운드에서 네트워크 호출
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // suspend fun predict(...) : PredictRes
                val res = com.example.maliciousurldetector.data.remote.RetrofitClient.api.predict(request)
                val raw = res.prediction.lowercase()
                val label = if (raw == "phishing") "피싱 의심" else "안전"
                DetectionHistory.add(
                    context,
                    DetectionHistory.Item(
                        url = url,
                        label = label,
                        time = System.currentTimeMillis()
                    )
                )

                val text = "$label\n$url"

                // 알림은 메인 스레드에서 띄울거
                withContext(Dispatchers.Main) {
                    com.example.maliciousurldetector.util.Notifier.showRisk(
                        context,
                        title = "문자 URL 분석 결과",
                        text = text
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("SmsReceiver", "ML 서버 호출 실패", e)
                withContext(Dispatchers.Main) {
                    Notifier.showRisk(
                        context,
                        title = "분석 실패 (서버 오류)",
                        text = "URL: $url\n서버에 연결할 수 없습니다."
                    )
                }
            }
        }
    }
}

