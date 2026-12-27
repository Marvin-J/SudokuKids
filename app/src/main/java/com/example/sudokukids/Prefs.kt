package com.example.sudokukids

import android.content.Context

/** 一条历史成绩：得分、用时(秒)、错误次数、达成时间(毫秒时间戳) */
class Record(val score: Int, val seconds: Int, val errors: Int, val time: Long)

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("sudoku_kids", Context.MODE_PRIVATE)

    var lastRoute: String
        get() = sp.getString("lastRoute", "menu") ?: "menu"
        set(v) { sp.edit().putString("lastRoute", v).apply() }

    var sound: Boolean
        get() = sp.getBoolean("sound", true)
        set(v) { sp.edit().putBoolean("sound", v).apply() }

    var vibrate: Boolean
        get() = sp.getBoolean("vibrate", true)
        set(v) { sp.edit().putBoolean("vibrate", v).apply() }

    /** 海岛地图的滚动位置：退出关卡后回到刚才的海岛，而不是回到顶部 */
    var mapScroll: Int
        get() = sp.getInt("mapScroll", 0)
        set(v) { sp.edit().putInt("mapScroll", v).apply() }

    /** 历史成绩，最新的在前，最多保留 50 条 */
    fun records(key: String): List<Record> {
        val raw = sp.getString("rec_$key", "") ?: ""
        if (raw.isEmpty()) return emptyList()
        return raw.split(";").mapNotNull {
            val p = it.split(",")
            try {
                if (p.size < 4) null else Record(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toLong())
            } catch (e: Exception) { null }
        }
    }

    private fun addRecord(key: String, r: Record) {
        val list = (listOf(r) + records(key)).take(50)
        val s = list.joinToString(";") { "${it.score},${it.seconds},${it.errors},${it.time}" }
        sp.edit().putString("rec_$key", s).apply()
    }

    fun best(key: String): Int = sp.getInt("best_$key", 0)
    fun bestTime(key: String): Int = sp.getInt("time_$key", 0)

    /** 返回 0=未超过最高分，1=首次成绩，2=打破历史记录 */
    fun saveScore(key: String, score: Int, seconds: Int, errors: Int = 0): Int {
        addRecord(key, Record(score, seconds, errors, System.currentTimeMillis()))
        val old = best(key)
        if (score > old || old == 0) {
            sp.edit().putInt("best_$key", score).putInt("time_$key", seconds).apply()
            return if (old == 0) 1 else 2
        }
        return 0
    }
}
