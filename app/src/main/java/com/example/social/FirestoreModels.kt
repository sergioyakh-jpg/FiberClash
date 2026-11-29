package com.example.social

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONObject

sealed interface SocialUiState<out T> {
    data object Loading : SocialUiState<Nothing>
    data class Success<T>(val data: T) : SocialUiState<T>
    data class Error(val message: String) : SocialUiState<Nothing>
}

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
    auth: FirebaseAuth
): Throwable {
    val user = auth.currentUser
    val payload = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.name)
        put("path", path ?: "")
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: JSONObject.NULL)
                put("email", user?.email ?: JSONObject.NULL)
                put("emailVerified", user?.isEmailVerified ?: false)
                put("isAnonymous", user?.isAnonymous ?: false)
            }
        )
    }
    Log.e("FirestoreError", "Firestore Error: $payload", error)
    return error
}

@Keep
@IgnoreExtraProperties
data class PlayerDirectoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val friendCode: String = "",
    val trophies: Int = 0,
    val masterLevel: Int = 1,
    val heroId: String = "NIKO",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerLookupDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val displayName: String = "",
    val friendCode: String = "",
    val trophies: Int = 0,
    val masterLevel: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntryDoc(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val displayName: String = "",
    val friendCode: String = "",
    val connectionType: String = "INTERNET",
    val trophies: Int = 0,
    val masterLevel: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequestDoc(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromFriendCode: String = "",
    val fromTrophies: Int = 0,
    val toUid: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupClanDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val groupCode: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberEntries: List<String> = emptyList(),
    val memberCount: Int = 0,
    val warMedals: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMembers(): List<ParsedGroupMember> = memberEntries.mapNotNull { entry ->
        val parts = entry.split('|')
        if (parts.size >= 4) {
            ParsedGroupMember(
                uid = parts[0],
                name = parts[1],
                role = parts[2],
                trophies = parts[3].toIntOrNull() ?: 0
            )
        } else null
    }
}

data class ParsedGroupMember(
    val uid: String,
    val name: String,
    val role: String,
    val trophies: Int
)

@Keep
@IgnoreExtraProperties
data class GroupMessageDoc(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionLobbyDoc(
    @DocumentId val id: String = "",
    val lobbyCode: String = "",
    val missionId: String = "",
    val missionTitle: String = "",
    val hostUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberEntries: List<String> = emptyList(),
    val memberCount: Int = 0,
    val status: String = "WAITING",
    val waveIndex: Int = 0,
    val bossHp: Int = 0,
    val lastEvent: String = "",
    val allyActionSeq: Int = 0,
    val allyLastAction: String = "",
    val botActionSeq: Int = 0,
    val botLastAction: String = "",
    val towersHp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMembers(): List<ParsedLobbyMember> = memberEntries.mapNotNull { entry ->
        val parts = entry.split('|')
        if (parts.size >= 4) {
            ParsedLobbyMember(
                uid = parts[0],
                name = parts[1],
                heroId = parts[2],
                level = parts[3].toIntOrNull() ?: 1
            )
        } else null
    }
}

data class ParsedLobbyMember(
    val uid: String,
    val name: String,
    val heroId: String,
    val level: Int
)

@Keep
@IgnoreExtraProperties
data class FriendDuelDoc(
    @DocumentId val id: String = "",
    val duelCode: String = "",
    val matchKind: String = "DUEL_1V1",
    val hostUid: String = "",
    val hostName: String = "",
    val hostHero: String = "NIKO",
    val hostLevel: Int = 1,
    val guestUid: String = "",
    val guestName: String = "",
    val guestHero: String = "NIKO",
    val guestLevel: Int = 1,
    val participantUids: List<String> = emptyList(),
    val status: String = "WAITING",
    val hostLastMove: String = "",
    val hostMoveSeq: Int = 0,
    val guestLastMove: String = "",
    val guestMoveSeq: Int = 0,
    val botLastMove: String = "",
    val botMoveSeq: Int = 0,
    val towersHp: String = "",
    val hostCrowns: Int = 0,
    val guestCrowns: Int = 0,
    val winnerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

