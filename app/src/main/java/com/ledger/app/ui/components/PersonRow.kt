package com.ledger.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ledger.app.data.*
import com.ledger.app.ui.theme.*
import com.ledger.app.util.Formatting
import kotlin.math.abs

val avatarColors = listOf(0xFF047657,0xFF7153BE,0xFFB95732,0xFF3269BC,0xFFAD426E,0xFF737220).map { Color(it) }
private val pastels = listOf(0xFF8DE5BD,0xFFC6B3FF,0xFFFFB88C,0xFF96CDFF,0xFFFFA7C7,0xFFE4DF89).map { Color(it) }

// Swap the default swatch with a deterministic color without changing the stored range.
fun swatch(personId: Long, index: Int): Int {
    val automatic = (personId % avatarColors.size).toInt()
    return when (index) {
        0 -> automatic
        automatic -> 0
        else -> index
    }
}

@Composable
fun Initials(person: PersonWithBalance, size: Dp = 44.dp) {
    val index = swatch(person.id,person.color)
    val tone = if(isNight) pastels[index] else avatarColors[index]
    val initials = person.name.trim().split(Regex("\\s+")).take(2).joinToString("") {
        it.take(if(it.firstOrNull()?.isHighSurrogate()==true) 2 else 1).uppercase()
    }
    Box(Modifier.size(size).background(tone.copy(if(isNight) .15f else .11f), CircleShape),
        contentAlignment=Alignment.Center) {
        Text(initials, color=tone,style=MaterialTheme.typography.titleSmall, maxLines=1)
    }
}

@Composable
fun PersonRow(person: PersonWithBalance, onClick: () -> Unit) {
    val statusColor = when {
        person.balance > 0 -> OwesMeGreen
        person.balance < 0 -> IOweRed
        else -> SettledGray
    }
    val statusText = when {
        person.balance > 0 -> tr("Owes you","लेना है")
        person.balance < 0 -> tr("You owe","देना है")
        else -> tr("Settled","हिसाब बराबर")
    }
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(horizontal=14.dp,vertical=13.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Initials(person)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(end=6.dp)) {
            Text(person.name,style=MaterialTheme.typography.titleSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(statusText + if(person.due != null && person.balance != 0L) " · ${Formatting.date(person.due)}" else "",
                style=MaterialTheme.typography.bodySmall,color=SettledGray)
        }
        if(person.balance==0L) Icon(Icons.Rounded.CheckCircleOutline,null,Modifier.size(20.dp),tint=SettledGray)
        else Figure(money(abs(person.balance)),MaterialTheme.typography.titleMedium,statusColor,Modifier.widthIn(max=152.dp))
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Rounded.ChevronRight,null,Modifier.size(18.dp),tint=SettledGray.copy(.65f))
    }
}
