package com.ledger.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledger.app.R
import com.ledger.app.data.*
import com.ledger.app.ui.components.*
import com.ledger.app.viewmodel.LedgerViewModel
import kotlin.math.abs

@Composable
fun HomeScreen(model: LedgerViewModel, person: (Long)->Unit, edit:(Long,Long)->Unit) {
    val people by model.people.collectAsStateWithLifecycle()
    val query by model.searchQuery.collectAsStateWithLifecycle()
    val settings = LocalSettings.current!!
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var add by rememberSaveable { mutableStateOf(false) }
    val tabs = listOf(tr("People","लोग"),tr("Reports","रिपोर्ट"),tr("Tools","साधन"),tr("Settings","सेटिंग"))
    val filled = listOf(Icons.Rounded.People,Icons.Rounded.InsertChart,Icons.Rounded.GridView,Icons.Rounded.Settings)
    val outline = listOf(Icons.Outlined.People,Icons.Outlined.InsertChart,Icons.Outlined.GridView,Icons.Outlined.Settings)
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    BackHandler(tab != 0) { tab = 0 }
    Scaffold(
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=20.dp,vertical=12.dp),
                verticalAlignment=Alignment.CenterVertically) {
                if(tab==0) {
                    Image(painterResource(R.drawable.ledger_mark),null,Modifier.size(35.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Text(if(tab==0) tr("Ledger","लेजर") else tabs[tab],style=MaterialTheme.typography.headlineMedium,
                    modifier=Modifier.weight(1f))
                if(tab==0) {
                    FilledTonalButton(onClick={ tab=2 },contentPadding=PaddingValues(horizontal=14.dp)) {
                        Icon(Icons.Rounded.Bolt,null,Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("Quick entry","तुरंत जोड़ें"))
                    }
                } else IconButton(onClick={ settings.hidden = !settings.hidden; settings.update() }) {
                    Icon(if(settings.hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        if(settings.hidden) tr("Show balances","शेष दिखाएँ") else tr("Hide balances","शेष छिपाएँ"))
                }
            }
        },
        bottomBar={
            Column {
                HorizontalDivider(color=colors.outlineVariant.copy(.7f))
                NavigationBar(containerColor=colors.surfaceContainerLow,tonalElevation=0.dp) {
                    tabs.forEachIndexed { index,label ->
                        val active=tab==index
                        NavigationBarItem(selected=active, onClick={
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            tab=index
                        },icon={ Icon(if(active) filled[index] else outline[index],null) },
                            label={ Text(label,maxLines=1) },
                            colors=NavigationBarItemDefaults.colors(selectedTextColor=colors.primary,
                                selectedIconColor=colors.onPrimaryContainer,indicatorColor=colors.primaryContainer))
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize(),contentAlignment=Alignment.TopCenter) {
            Crossfade(tab,Modifier.widthIn(max=680.dp),label="Ledger pages") { current ->
                when(current) {
                    0 -> People(people,query,{ model.searchQuery.value=it },person,{ add=true })
                    1 -> Reports(model,edit)
                    2 -> Tools(model,people,person)
                    3 -> Settings(model)
                }
            }
        }
        if(add) AddPersonDialog(onDismiss={ add=false },onConfirm={ name ->
            add=false
            model.searchQuery.value=""
            model.addPerson(name,person)
        })
    }
}

@Composable
private fun People(people:List<PersonWithBalance>, query:String, search:(String)->Unit, person:(Long)->Unit, add:()->Unit) {
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var sorting by remember { mutableStateOf(false) }
    val filtered = remember(people,query,sort) {
        val matches=people.filter { it.name.contains(query.trim(),true) }
        when(sort) {
            1 -> matches.sortedByDescending { abs(it.balance) }
            2 -> matches.sortedBy { it.due ?: Long.MAX_VALUE }
            else -> matches
        }
    }
    val owed = people.sumOf { it.balance.coerceAtLeast(0L) }
    val owe = people.sumOf { (-it.balance).coerceAtLeast(0L) }
    val due = people.filter { it.balance!=0L && it.due!=null && it.due<=System.currentTimeMillis() }.sortedBy { it.due }
    val colors = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp,4.dp,18.dp,24.dp)) {
        item {
            BalanceCard(tr("Net balance","शुद्ध शेष"),owed-owe,tr("You're owed","लेना है"),owed,tr("You owe","देना है"),owe)
        }
        if(due.isNotEmpty()) item {
            TextButton(onClick={ person(due.first().id) }) {
                Icon(Icons.Outlined.Schedule,null,Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("${due.size} due · Review ${due.first().name}","${due.size} बकाया · ${due.first().name} देखें"))
            }
        }
        if(people.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=44.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.GroupAdd,null,Modifier.size(76.dp).background(colors.primaryContainer,CircleShape)
                    .padding(18.dp),tint=colors.onPrimaryContainer)
                Spacer(Modifier.height(18.dp))
                Text(tr("Who owes whom?","किसे कितना देना है?"),style=MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(tr("Add a person to start tracking money you give and receive.","लेन-देन दर्ज करने के लिए व्यक्ति जोड़ें।"),
                    color=colors.onSurfaceVariant,textAlign=TextAlign.Center,style=MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(18.dp))
                AddButton(add)
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth().padding(top=16.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(tr("People","लोग"),style=MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(8.dp))
                    Text(people.size.toString(),Modifier.background(colors.surfaceContainerHighest,CircleShape)
                        .padding(horizontal=8.dp,vertical=3.dp),style=MaterialTheme.typography.labelMedium,color=colors.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    AddButton(add)
                }
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    SearchBox(query,search,tr("Search people","व्यक्ति खोजें"),Modifier.weight(1f))
                    Box {
                        Surface(onClick={ sorting=true },modifier=Modifier.size(50.dp),
                            color=if(sort==0) colors.surfaceContainer else colors.primaryContainer,
                            border=BorderStroke(1.dp,colors.outlineVariant),shape=RoundedCornerShape(16.dp)) {
                            Icon(Icons.Rounded.Tune,tr("Sort people","क्रम चुनें"),Modifier.padding(14.dp))
                        }
                        DropdownMenu(sorting,{ sorting=false }) {
                            listOf(tr("Name","नाम"),tr("Largest balance","सबसे बड़ी राशि"),tr("Due date","देय तारीख")).forEachIndexed { i,label ->
                                DropdownMenuItem(text={ Text(label) },onClick={ sort=i; sorting=false },
                                    trailingIcon={ if(sort==i) Icon(Icons.Rounded.Check,null) })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if(filtered.isEmpty()) item {
                Text(tr("No matching people","कोई नहीं मिला"),Modifier.fillMaxWidth().padding(22.dp),
                    color=colors.onSurfaceVariant,textAlign=TextAlign.Center)
            }
            itemsIndexed(filtered,key={ _,p -> p.id }) { index,p ->
                val top=if(index==0) 20.dp else 0.dp
                val bottom=if(index==filtered.lastIndex) 20.dp else 0.dp
                Column(Modifier.clip(RoundedCornerShape(top,top,bottom,bottom)).background(colors.surfaceContainer)) {
                    PersonRow(p) { person(p.id) }
                    if(index<filtered.lastIndex) HorizontalDivider(Modifier.padding(start=70.dp,end=14.dp),
                        color=colors.outlineVariant.copy(.75f))
                }
            }
        }
    }
}

@Composable private fun AddButton(add:()->Unit) {
    Button(onClick=add,contentPadding=PaddingValues(horizontal=15.dp,vertical=8.dp)) {
        Icon(Icons.Rounded.Add,null,Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(tr("Add person","व्यक्ति जोड़ें"))
    }
}

@Composable
fun Options(labels: List<String>, selected: Int, choose:(Int)->Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { index,label ->
            FilterChip(selected==index,{ choose(index) },{ Text(label) },shape=CircleShape)
        }
    }
}

@Composable
fun Section(title:String,icon:ImageVector?=null,content:@Composable ColumnScope.()->Unit) {
    val colors=MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),
        colors=CardDefaults.cardColors(containerColor=colors.surfaceContainer)) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                if(icon!=null) Icon(icon,null,Modifier.size(35.dp).background(colors.primaryContainer,RoundedCornerShape(12.dp))
                    .padding(8.dp),tint=colors.onPrimaryContainer)
                Text(title,style=MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}
