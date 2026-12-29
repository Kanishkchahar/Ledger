package com.ledger.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.data.*
import kotlin.random.Random

private val mint = Color(0xFFA2F7D2)
private val apricot = Color(0xFFFFBEA0)

/** A fixed horizon with a resizable sky, drawn once per card size. */
private fun Modifier.landscape(wideAmount: Boolean) = drawWithCache {
    val w = size.width
    val h = size.height
    val scale = minOf(w / 360f, h / 184f)
    val sky = Brush.linearGradient(listOf(Color(0xFF122F34), Color(0xFF07564E), Color(0xFF239B7D)),
        Offset.Zero, Offset(w, h*.4f))
    val base = Brush.verticalGradient(listOf(Color.Transparent,Color(0xFF0A3D39)), h*.42f, h*.68f)
    val sun = Offset(w-65*scale, 47*scale)
    val glow = Brush.radialGradient(listOf(Color(0x99D2FFD1), Color.Transparent), sun, 75*scale)
    val random = Random(42)
    val stars = List(25) { Offset(w-random.nextFloat()*176*scale,random.nextFloat()*55*scale) }
    // Mountain coordinates are measured from the top right corner.
    fun ridge(vararg points: Int) = Path().apply {
        moveTo(w-points[0]*scale,h)
        for(i in points.indices step 2) lineTo(w-points[i]*scale,points[i+1]*scale)
        lineTo(w,h)
        close()
    }
    val distant = ridge(245,122, 185,77, 157,83, 116,51, 101,62, 91,58, 60,74, 28,49, 19,54, 0,43)
    val middle = ridge(244,129, 175,83, 147,65, 131,73, 118,71, 91,86, 66,73, 56,70, 24,51, 0,55)
    val near = ridge(300,152, 203,93, 175,94, 154,84, 116,93, 92,89, 60,84, 31,66, 0,54)
    val forest = Path()
    repeat(64) {
        val x = random.nextFloat()*105
        val y = 61 + x*.41f
        val tall = (7+random.nextFloat()*23)*(1-x/130)
        repeat(4) { level ->
            val half = tall*(.08f+.023f*level)
            val top = y-tall+level*tall*.19f
            forest.moveTo(w-x*scale,top*scale)
            forest.lineTo(w-(x-half)*scale,(top+tall*.47f)*scale)
            forest.lineTo(w-(x+half)*scale,(top+tall*.47f)*scale)
            forest.close()
        }
    }
    val shade = Brush.horizontalGradient(0f to Color(0xFF103C38), .38f to Color(0xF310423C), (if(wideAmount) .95f else .78f) to Color.Transparent)
    val contrast = Brush.verticalGradient(listOf(Color.Transparent,Color(0x90103533)),h*.18f,h*.50f)
    onDrawBehind {
        drawRect(sky)
        drawRect(glow)
        stars.forEachIndexed { index, star -> drawCircle(Color.White.copy(.58f),scale*if(index%3==0) .85f else .47f,star) }
        drawCircle(Color(0xFFFFEDBE), 18*scale, sun)
        drawPath(distant,Color(0xFF52AE91))
        drawPath(middle,Color(0xFF237D6C))
        drawPath(near,Color(0xFF10594F))
        drawPath(forest,Color(0xFF10594F))
        drawRect(shade)
        drawRect(base)
        if(wideAmount) drawRect(contrast)
    }
}

@Composable
fun Figure(text: String, style: TextStyle, color: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val size = style.fontSize.value
    val scale = when {
        text.length > 14 -> .68f
        text.length > 11 -> .78f
        text.length > 9 -> .9f
        else -> 1f
    }
    Text(text, modifier, style=style, fontSize=(size * scale).sp, color=color)
}

@Composable
fun BalanceCard(
    title:String, amount:Long, incomingLabel:String, incoming:Long, outgoingLabel:String, outgoing:Long
) {
    val settings = LocalSettings.current!!
    val total = money(amount)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).landscape(total.length>10)
        .border(1.dp, Color.White.copy(.12f), RoundedCornerShape(26.dp))
        .padding(horizontal=20.dp).padding(top=9.dp,bottom=19.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(title,style=MaterialTheme.typography.labelLarge,color=Color(0xFFD1EFE6))
            IconButton(onClick={ settings.hidden = !settings.hidden; settings.update() }) {
                Icon(if(settings.hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    tr(if(settings.hidden) "Show balances" else "Hide balances",if(settings.hidden) "शेष दिखाएँ" else "शेष छिपाएँ"),
                    modifier=Modifier.size(19.dp),tint=Color(0xFFC0E1D8))
            }
        }
        Figure(total,MaterialTheme.typography.displaySmall,Color.White,
            Modifier.offset(y=(-6).dp))
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color=Color.White.copy(.18f))
        Spacer(Modifier.height(15.dp))
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Metric(incomingLabel, incoming, true, Modifier.weight(1f))
            VerticalDivider(Modifier.height(36.dp),color=Color.White.copy(.18f))
            Metric(outgoingLabel, outgoing, false, Modifier.weight(1f).padding(start=16.dp))
        }
    }
}

@Composable private fun Metric(label:String, amount:Long, incoming:Boolean, modifier:Modifier) {
    val color = if(incoming) mint else apricot
    Column(modifier) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Icon(if(incoming) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,null,
                Modifier.size(19.dp).background(color.copy(.15f),CircleShape).padding(3.dp), tint=color)
            Text(label,style=MaterialTheme.typography.labelMedium,color=Color(0xFFD8ECE7))
        }
        Spacer(Modifier.height(4.dp))
        Figure(money(amount),MaterialTheme.typography.titleMedium,Color.White)
    }
}
