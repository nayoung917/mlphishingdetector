package com.example.maliciousurldetector.domain

object RiskScorer {
    // 자주 쓰이는 피싱 키워드
    private val suspicious = listOf(
        "verify","login","secure","account","bank","password","confirm","update"
    )


    fun score(url: String): Double {
        var s = 0.0
        if (url.length > 80) s += 0.15                     // 지나치게 긴 URL
        if (url.count { it in "-_=@%$" } > 5) s += 0.10    // 특수문자 많음
        if (suspicious.any { url.contains(it, true) }) s += 0.25
        if (Regex("^https?://\\d+\\.\\d+\\.\\d+\\.\\d+").containsMatchIn(url)) s += 0.18 // IP 도메인
        val digitRatio = url.count { it.isDigit() }.toDouble() / url.length.coerceAtLeast(1)
        if (digitRatio > 0.3) s += 0.08                    // 숫자 비율 높음
        return s.coerceIn(0.0, 1.0)
    }
}
