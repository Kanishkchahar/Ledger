package com.ledger.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ledger.app.data.tr

@Composable
fun SearchBox(value:String, change:(String)->Unit, hint:String, modifier:Modifier=Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Row(modifier.heightIn(min=50.dp).clip(shape).background(colors.surfaceContainer)
        .border(1.dp,colors.outlineVariant,shape).padding(start=15.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Icon(Icons.Rounded.Search,null,Modifier.size(21.dp),tint=colors.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        BasicTextField(value,change,modifier=Modifier.weight(1f).semantics { contentDescription = hint }.padding(vertical=13.dp),
            textStyle=MaterialTheme.typography.bodyMedium.copy(color=colors.onSurface),singleLine=true,
            cursorBrush=SolidColor(colors.primary),decorationBox={ field ->
                Box {
                    if(value.isEmpty()) Text(hint,style=MaterialTheme.typography.bodyMedium,color=colors.onSurfaceVariant)
                    field()
                }
            })
        if(value.isNotEmpty()) IconButton(onClick={ change("") }) {
            Icon(Icons.Rounded.Close,tr("Clear search","खोज हटाएँ"),Modifier.size(20.dp))
        } else Spacer(Modifier.width(12.dp))
    }
}

@Composable
fun Segments(labels:List<String>,selected:Int,choose:(Int)->Unit) {
    val colors=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(17.dp))
        .background(colors.surfaceContainerHighest).padding(4.dp)) {
        labels.forEachIndexed { index,label ->
            val active=index==selected
            Box(Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                .background(if(active) colors.primary else Color.Transparent)
                .selectable(active,role=Role.Tab) { choose(index) }
                .heightIn(min=42.dp).padding(horizontal=4.dp,vertical=8.dp),contentAlignment=Alignment.Center) {
                Text(label,style=MaterialTheme.typography.labelLarge,
                    color=if(active) colors.onPrimary else colors.onSurfaceVariant,
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable
fun FlowArrow(incoming:Boolean) {
    val tint=if(incoming) com.ledger.app.ui.theme.OwesMeGreen else com.ledger.app.ui.theme.IOweRed
    Icon(if(incoming) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,null,
        Modifier.size(38.dp).background(tint.copy(.12f),RoundedCornerShape(13.dp)).padding(9.dp),tint=tint)
}

@Composable
fun ThemeChoices(selected:Int, choose:(Int)->Unit) {
    val labels=listOf(tr("System","सिस्टम"),tr("Light","हल्का"),tr("Dark","गहरा"),"AMOLED")
    Row(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        labels.forEachIndexed { index,label ->
            val active = selected==index
            val color = if(active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            val shape = RoundedCornerShape(12.dp)
            Column(Modifier.weight(1f).clip(shape).selectable(active,role=Role.RadioButton) { choose(index) },
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Box(Modifier.fillMaxWidth().height(68.dp).clip(shape).border(if(active) 2.dp else 1.dp,
                    if(active) color else MaterialTheme.colorScheme.outlineVariant,shape)) {
                    Canvas(Modifier.matchParentSize()) {
                        val w=size.width
                        val h=size.height
                        fun preview(night:Boolean) {
                            drawRect(if(index==3) Color.Black else if(night) Color(0xFF12181B) else Color(0xFFF4F6F4))
                            drawRoundRect(if(night) Color(0xFF2D725C) else Color(0xFF07654F),
                                androidx.compose.ui.geometry.Offset(w*.12f,h*.16f),androidx.compose.ui.geometry.Size(w*.76f,h*.34f),
                                androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
                            repeat(2) { row ->
                                val ink=if(night) Color(0xFF758481) else Color(0xFFACBEB7)
                                val y=h*(.65f+.17f*row)
                                drawCircle(ink,3.dp.toPx(),androidx.compose.ui.geometry.Offset(w*.2f,y))
                                drawLine(ink,androidx.compose.ui.geometry.Offset(w*.34f,y),
                                    androidx.compose.ui.geometry.Offset(w*.8f,y),3.dp.toPx(),StrokeCap.Round)
                            }
                        }
                        preview(index>=2)
                        if(index==0) {
                            drawContext.canvas.save()
                            drawContext.canvas.clipRect(w/2,0f,w,h)
                            preview(true)
                            drawContext.canvas.restore()
                        }
                    }
                    if(active) Icon(Icons.Rounded.CheckCircle,null,Modifier.align(Alignment.TopEnd)
                        .padding(4.dp).size(18.dp).background(Color(0xFF004B39),RoundedCornerShape(50)),tint=Color(0xFF96E9C6))
                }
                Text(label,color=color,style=MaterialTheme.typography.labelSmall)
            }
        }
    }
}
