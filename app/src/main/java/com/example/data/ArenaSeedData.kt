package com.example.data

import com.google.firebase.firestore.FieldValue
import java.util.Calendar

object ArenaSeedData {
    const val PITCH_MAPS_URL = "https://maps.app.goo.gl/z5MURnmua8P5gyU68"
    const val FIXED_MATCH_ID = "match_saturday_fixed"

    fun nextSaturday2AmEpochMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 2)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = cal.get(Calendar.DAY_OF_WEEK)
        var daysUntilSaturday = (Calendar.SATURDAY - today + 7) % 7
        if (daysUntilSaturday == 0 && cal.timeInMillis <= nowMs) {
            daysUntilSaturday = 7
        }
        cal.add(Calendar.DAY_OF_YEAR, daysUntilSaturday)
        return cal.timeInMillis
    }

    fun balanceTeams(players: List<MatchPlayer>): Pair<List<String>, List<String>> {
        val gks = players.filter { it.resolvedPosition == PlayerPosition.GK }.shuffled()
        val defs = players.filter { it.resolvedPosition == PlayerPosition.DEF }.shuffled()
        val mids = players.filter { it.resolvedPosition == PlayerPosition.MID }.shuffled()
        val fwds = players.filter { it.resolvedPosition == PlayerPosition.FWD }.shuffled()
        val ordered = gks + defs + mids + fwds
        val blue = mutableListOf<String>()
        val gold = mutableListOf<String>()
        ordered.forEachIndexed { idx, player ->
            if (idx % 2 == 0) blue.add(player.name) else gold.add(player.name)
        }
        return blue to gold
    }

    fun initialConfirmedPlayers(): List<MatchPlayer> = listOf(
        MatchPlayer("أحمد المنظم", PlayerPosition.GK.code, 1L, "المنظم"),
        MatchPlayer("إسلام طارق", PlayerPosition.GK.code, 16L, ""),
        MatchPlayer("محمد الشناوي", PlayerPosition.DEF.code, 4L, ""),
        MatchPlayer("طارق مصطفى", PlayerPosition.DEF.code, 5L, ""),
        MatchPlayer("حازم إمام", PlayerPosition.DEF.code, 2L, ""),
        MatchPlayer("يوسف النجار", PlayerPosition.MID.code, 8L, ""),
        MatchPlayer("عمر حسن", PlayerPosition.MID.code, 10L, "هداف"),
        MatchPlayer("مصطفى فتحي", PlayerPosition.MID.code, 6L, ""),
        MatchPlayer("زياد عبد الرحمن", PlayerPosition.FWD.code, 9L, ""),
        MatchPlayer("محمود علاء", PlayerPosition.FWD.code, 11L, "")
    )

    fun initialWaitlistPlayers(): List<MatchPlayer> = listOf(
        MatchPlayer("أدهم سعد", PlayerPosition.MID.code, 14L, ""),
        MatchPlayer("رامي هاني", PlayerPosition.FWD.code, 19L, "")
    )

    fun defaultProfilePayload(uid: String, displayName: String, email: String): Map<String, Any> {
        val safeName = displayName.trim().ifEmpty { "كابتن جديد" }.take(60)
        return mapOf(
            "userId" to uid,
            "nickname" to safeName,
            "phone" to "",
            "email" to email.take(120),
            "position" to PlayerPosition.MID.code,
            "jerseyNumber" to 10L,
            "matchesPlayed" to 24L,
            "goals" to 17L,
            "mvpAwards" to 5L,
            "attendanceRate" to 92L,
            "reminderTwoHours" to true,
            "newMatchAlert" to true,
            "waitlistPromoAlert" to true,
            "onboardingDone" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun initialMatches(): List<Pair<String, Map<String, Any>>> {
        val confirmed = initialConfirmedPlayers()
        val waitlist = initialWaitlistPlayers()
        val (blue, gold) = listOf(
            "أحمد المنظم", "محمد الشناوي", "حازم إمام", "عمر حسن", "زياد عبد الرحمن"
        ) to listOf(
            "إسلام طارق", "طارق مصطفى", "يوسف النجار", "مصطفى فتحي", "محمود علاء"
        )
        val satKickoff = nextSaturday2AmEpochMs()
        val wedKickoff = satKickoff + 4L * 24L * 60L * 60L * 1000L

        val fixedMatch = mapOf(
            "title" to "ماتش السبت الثابت",
            "pitchName" to "ملعب MatchDay Arena",
            "locationUrl" to PITCH_MAPS_URL,
            "dayLabel" to "كل سبت",
            "timeLabel" to "2:00 ص – 4:00 ص",
            "kickoffEpochMs" to satKickoff,
            "pricePerPlayer" to 120L,
            "capacity" to 14L,
            "recurring" to true,
            "status" to MatchStatus.OPEN.code,
            "confirmedPlayers" to confirmed.map { it.toMap() },
            "waitlistPlayers" to waitlist.map { it.toMap() },
            "blueTeamNames" to blue,
            "goldTeamNames" to gold,
            "autoBalanced" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val friendlyMatch = mapOf(
            "title" to "تقسيمة نص الأسبوع الودية",
            "pitchName" to "ملعب النجيل الصناعي",
            "locationUrl" to PITCH_MAPS_URL,
            "dayLabel" to "الأربعاء القادم",
            "timeLabel" to "11:00 م – 12:30 ص",
            "kickoffEpochMs" to wedKickoff,
            "pricePerPlayer" to 95L,
            "capacity" to 12L,
            "recurring" to false,
            "status" to MatchStatus.OPEN.code,
            "confirmedPlayers" to confirmed.take(6).map { it.toMap() },
            "waitlistPlayers" to emptyList<Map<String, Any>>(),
            "blueTeamNames" to confirmed.take(3).map { it.name },
            "goldTeamNames" to confirmed.drop(3).take(3).map { it.name },
            "autoBalanced" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return listOf(
            FIXED_MATCH_ID to fixedMatch,
            "match_wednesday_friendly" to friendlyMatch
        )
    }

    fun initialPastMatches(): List<Pair<String, Map<String, Any>>> = listOf(
        "pm_dec_19" to mapOf(
            "dateLabel" to "السبت ١٩ ديسمبر",
            "blueScore" to 6L,
            "goldScore" to 4L,
            "topScorer" to "عمر حسن",
            "topScorerGoals" to 3L,
            "mvpName" to "عمر حسن",
            "mvpCandidates" to listOf("عمر حسن", "زياد عبد الرحمن", "أحمد المنظم", "إسلام طارق"),
            "mvpVotes" to mapOf("عمر حسن" to 6L, "زياد عبد الرحمن" to 3L, "أحمد المنظم" to 2L, "إسلام طارق" to 1L),
            "userVotedMvp" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "pm_dec_12" to mapOf(
            "dateLabel" to "السبت ١٢ ديسمبر",
            "blueScore" to 5L,
            "goldScore" to 5L,
            "topScorer" to "زياد عبد الرحمن",
            "topScorerGoals" to 3L,
            "mvpName" to "إسلام طارق",
            "mvpCandidates" to listOf("إسلام طارق", "زياد عبد الرحمن", "يوسف النجار"),
            "mvpVotes" to mapOf("إسلام طارق" to 5L, "زياد عبد الرحمن" to 4L, "يوسف النجار" to 2L),
            "userVotedMvp" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "pm_dec_05" to mapOf(
            "dateLabel" to "السبت ٥ ديسمبر",
            "blueScore" to 3L,
            "goldScore" to 7L,
            "topScorer" to "محمود علاء",
            "topScorerGoals" to 4L,
            "mvpName" to "محمود علاء",
            "mvpCandidates" to listOf("محمود علاء", "مصطفى فتحي", "طارق مصطفى"),
            "mvpVotes" to mapOf("محمود علاء" to 7L, "مصطفى فتحي" to 3L, "طارق مصطفى" to 2L),
            "userVotedMvp" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun initialMessages(): List<Pair<String, Map<String, Any>>> = listOf(
        "msg_seed_1" to mapOf(
            "senderName" to "أحمد المنظم",
            "senderTag" to "المنظم",
            "text" to "يا رجالة التجمع يوم السبت الساعة ١:٤٥ ص عند البوابة عشان ننزل الملعب في ميعادنا بالظبط ⚽🔥",
            "timeLabel" to "8:30 م",
            "pinned" to true,
            "fromMe" to false,
            "reactions" to mapOf("🔥" to 7L, "⚽" to 5L, "👑" to 3L),
            "sortOrder" to 1L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "msg_seed_2" to mapOf(
            "senderName" to "عمر حسن",
            "senderTag" to "هداف",
            "text" to "أنا جايب الكورة الجديدة معايا والنهارده ناويين على هاتريك في الفريق الذهبي 😂",
            "timeLabel" to "8:42 م",
            "pinned" to false,
            "fromMe" to false,
            "reactions" to mapOf("😂" to 6L, "🔥" to 4L),
            "sortOrder" to 2L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "msg_seed_3" to mapOf(
            "senderName" to "إسلام طارق",
            "senderTag" to "حارس",
            "text" to "المرة اللي فاتت شلتلك ٣ انفرادات يا عمر.. استنى عليا السبت الجاي!",
            "timeLabel" to "8:47 م",
            "pinned" to false,
            "fromMe" to false,
            "reactions" to mapOf("😂" to 5L, "👑" to 2L),
            "sortOrder" to 3L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "msg_seed_4" to mapOf(
            "senderName" to "زياد عبد الرحمن",
            "senderTag" to "",
            "text" to "متنسوش بعد الماتش نطلع نفطر فول وطعمية زي كل مرة 👌",
            "timeLabel" to "9:05 م",
            "pinned" to false,
            "fromMe" to false,
            "reactions" to mapOf("🔥" to 8L, "👑" to 4L),
            "sortOrder" to 4L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun initialPolls(): List<Pair<String, Map<String, Any>>> = listOf(
        "poll_jerseys" to mapOf(
            "question" to "نلعب بأطقم إيه الماتش الجاي؟",
            "options" to listOf("أزرق × ذهبي (رسمي)", "أبيض × أسود", "أحمر × كحلي"),
            "votes" to mapOf("0" to 8L, "1" to 3L, "2" to 2L),
            "selectedOptionIndex" to -1L,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "poll_after_match" to mapOf(
            "question" to "خروجة بعد ماتش الفجر؟",
            "options" to listOf("فطار فول وطعمية", "قهوة وكشري", "نروح على طول"),
            "votes" to mapOf("0" to 9L, "1" to 4L, "2" to 1L),
            "selectedOptionIndex" to -1L,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}
