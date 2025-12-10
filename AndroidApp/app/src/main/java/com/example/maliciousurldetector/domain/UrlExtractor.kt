package com.example.maliciousurldetector.domain

import java.util.regex.Pattern

object UrlExtractor {
    // 심플한 URL 패턴(MVP 용)
    private val pattern: Pattern = Pattern.compile(
        "(" +
                "(https?://[^\\s]+)" +      // http/https
                "|" +
                "(www\\.[^\\s]+)" +         // www. 로 시작
                ")",
        Pattern.CASE_INSENSITIVE
    )

    fun extract(text: String): List<String> {
        val m = pattern.matcher(text)
        val result = mutableListOf<String>()
        while (m.find()) {
            var u = m.group(1)
            if (u.startsWith("www.", ignoreCase = true)) u = "http://$u"
            result.add(u)
        }
        return result
    }
}
