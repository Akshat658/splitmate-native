@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.splitmate.nativeapp

import android.os.Bundle
import android.content.Intent
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONArray
import java.time.LocalDate
import kotlin.math.hypot

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);enableEdgeToEdge();setContent{SplitMate(viewModel())}}
}
private val Mint=Color(0xFFBDEB83)
private val Ink=Color(0xFF17382E)
private val light=lightColorScheme(primary=Color(0xFF336B50),onPrimary=Color.White,primaryContainer=Color(0xFFDCEFCB),onPrimaryContainer=Ink,background=Color(0xFFF6F7F2),surface=Color.White,surfaceVariant=Color(0xFFE9EDE4),onSurface=Color(0xFF1E3028),error=Color(0xFFB44C32))
private val dark=darkColorScheme(primary=Mint,onPrimary=Ink,primaryContainer=Color(0xFF304B37),background=Color(0xFF101B18),surface=Color(0xFF1C2924),surfaceVariant=Color(0xFF2B3B31),onSurface=Color(0xFFE7F2E7),error=Color(0xFFFFAA90))
private val tabs=listOf("Circles","People","Activity","Account")
private val tabIcons=listOf(Icons.Rounded.Groups,Icons.Rounded.Person,Icons.Rounded.ReceiptLong,Icons.Rounded.Settings)
private val categories=listOf("Food","Transport","Shopping","Sports","Other")
private val kinds=listOf("other","trip","home","couple","direct")
private fun kindName(k:String)=when(k){"trip"->"Travel";"home"->"Home";"couple"->"Together";"direct"->"One-to-one";else->"General"}
private fun now()=LocalDate.now().toString()
private fun path(g:JSONObject)="/api/groups/"+g.id()
private fun memberId(g:JSONObject)=g.optString("myMemberId")
private fun net(g:JSONObject)=balances(g)[memberId(g)]?:0
private fun balanceText(n:Long)=when{n>0->"You get back "+money(n);n<0->"You owe "+money(-n);else->"All settled"}
private fun groupIcon(k:String)=when(k){"trip"->Icons.Rounded.Flight;"home"->Icons.Rounded.Home;"couple"->Icons.Rounded.Favorite;"direct"->Icons.Rounded.Person;else->Icons.Rounded.Groups}
private fun catIcon(k:String)=when(k){"Food"->Icons.Rounded.Restaurant;"Transport"->Icons.Rounded.DirectionsCar;"Shopping"->Icons.Rounded.ShoppingBag;"Sports"->Icons.Rounded.SportsBasketball;else->Icons.Rounded.ReceiptLong}
@Composable private fun Balance(n:Long,modifier:Modifier=Modifier){Text(balanceText(n),modifier,color=if(n<0)MaterialTheme.colorScheme.error else if(n>0)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,fontWeight=FontWeight.SemiBold)}
@Composable private fun Avatar(name:String){Surface(shape=RoundedCornerShape(15.dp),color=MaterialTheme.colorScheme.primaryContainer,modifier=Modifier.size(46.dp)){Box(contentAlignment=Alignment.Center){Text(name.take(2).uppercase(),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)}}}
@Composable private fun Heading(title:String,subtitle:String?=null){Column(Modifier.padding(vertical=12.dp)){Text(title,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.ExtraBold,letterSpacing=(-1).sp);subtitle?.let{Text(it,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
@Composable private fun Panel(content:@Composable ColumnScope.()->Unit){Surface(color=MaterialTheme.colorScheme.surface,shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)}}
@Composable private fun Field(value:String,onChange:(String)->Unit,label:String,number:Boolean=false,modifier:Modifier=Modifier.fillMaxWidth()){OutlinedTextField(value,onChange,modifier,label={Text(label)},singleLine=true,shape=RoundedCornerShape(14.dp),keyboardOptions=KeyboardOptions(keyboardType=if(number)KeyboardType.Decimal else KeyboardType.Text))}
@Composable private fun DateField(value:String,change:(String)->Unit){val ctx=LocalContext.current
 OutlinedButton(onClick={val d=runCatching{LocalDate.parse(value)}.getOrDefault(LocalDate.now());android.app.DatePickerDialog(ctx,{_,y,m,day->change(LocalDate.of(y,m+1,day).toString())},d.year,d.monthValue-1,d.dayOfMonth).show()},modifier=Modifier.fillMaxWidth()){Icon(Icons.Rounded.CalendarMonth,null);Spacer(Modifier.width(8.dp));Text(value)}
}
@Composable private fun LabelRow(title:String,sub:String="",onClick:()->Unit){Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick=onClick).padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold);if(sub.isNotBlank())Text(sub,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};Icon(Icons.Rounded.ChevronRight,null)}}
@Composable private fun SplitMate(vm:AppModel){
 val ctx=LocalContext.current
 val pref=remember{ctx.getSharedPreferences("appearance",0)}
 var mode by remember {mutableStateOf(pref.getString("theme","System")?:"System")}
 val system=isSystemInDarkTheme()
 MaterialTheme(colorScheme=if(mode=="Dark"||(mode=="System"&&system))dark else light){
 var tab by rememberSaveable{mutableIntStateOf(0)}
 var groupId by rememberSaveable{mutableStateOf<String?>(null)}
 var screen by rememberSaveable{mutableStateOf("home")}
 var expenseId by rememberSaveable{mutableStateOf<String?>(null)}
 var search by rememberSaveable{mutableStateOf("")}
 var editGroup by rememberSaveable{mutableStateOf<String?>(null)}
 val g=vm.groups.find{it.id()==groupId}
 val editing=g?.objects("expenses")?.find{it.id()==expenseId}
 val haptic=LocalHapticFeedback.current
 val snackbar=remember{SnackbarHostState()}
 LaunchedEffect(vm.notice){vm.notice?.let{snackbar.showSnackbar(it);vm.dismissNotice()}}
 LaunchedEffect(vm.signedIn){if(!vm.signedIn){screen="home";groupId=null;expenseId=null}}
 LaunchedEffect(vm.signedIn){while(vm.signedIn){delay(45000);vm.refresh()}}
 fun back(){when(screen){"expense"->{screen=if(expenseId!=null)"detail" else if(groupId!=null)"group" else "home"};"detail","groupSettings","member","totals"->screen="group";"group"->{screen="home";groupId=null};else->{screen="home";groupId=null}}}
 BackHandler(vm.signedIn&&screen!="home"){back()}
 Scaffold(snackbarHost={SnackbarHost(snackbar)},containerColor=MaterialTheme.colorScheme.background,
 topBar={if(vm.signedIn)TopAppBar(title={Text(when(screen){"home"->"splitmate";"group"->g?.label()?:"Circle";"expense"->if(expenseId==null)"Add expense" else "Edit expense";"detail"->"Expense";"create"->"Create circle";"groupSettings"->"Circle settings";"member"->"Add member";"totals"->"Circle totals";else->"Account"},fontWeight=FontWeight.Bold)},navigationIcon={if(screen!="home")IconButton(onClick={back()}){Icon(Icons.Rounded.ArrowBack,"Back")}},actions={if(screen=="home"||screen=="group")IconButton(onClick={vm.refresh()}){Icon(Icons.Rounded.Refresh,"Refresh")};if(screen=="group")IconButton(onClick={screen="groupSettings"}){Icon(Icons.Rounded.Settings,"Circle settings")}})},
 bottomBar={if(vm.signedIn&&screen=="home")NavigationBar(containerColor=MaterialTheme.colorScheme.surface){tabs.forEachIndexed{i,t->NavigationBarItem(selected=tab==i,onClick={tab=i;search="";haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)},icon={Icon(tabIcons[i],t)},label={Text(t)})}}},
 floatingActionButton={if(vm.signedIn&&vm.data!=null&&!vm.busy&&(screen=="home"&&tab!=3||screen=="group"))ExtendedFloatingActionButton(onClick={haptic.performHapticFeedback(HapticFeedbackType.LongPress);expenseId=null;if(vm.groups.isEmpty()){editGroup=null;screen="create"} else screen="expense"},icon={Icon(Icons.Rounded.Add,null)},text={Text("Add expense",fontWeight=FontWeight.Bold)},containerColor=Mint,contentColor=Ink,shape=RoundedCornerShape(28.dp))}){pad->
 Box(Modifier.fillMaxSize().padding(pad)){
 if(!vm.signedIn)Login(vm)
 else if(vm.data==null){Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){if(vm.busy)CircularProgressIndicator();Text("Connecting to your circles");TextButton(onClick={vm.refresh()}){Text("Retry")};TextButton(onClick={vm.logout()}){Text("Sign out")}}}
 else AnimatedContent(targetState=screen,transitionSpec={fadeIn(tween(180))+slideInHorizontally(tween(250)){it/12} togetherWith fadeOut(tween(120))},label="screen"){s->
 when(s){
 "home"->when(tab){0->Circles(vm.groups,search,{search=it},{groupId=it.id();screen="group"},{editGroup=null;screen="create"});1->People(vm.groups,search,{search=it},{groupId=it.id();screen="group"},{screen="create";editGroup="direct"});2->ActivityFeed(vm.groups,search,{search=it},{a,b->groupId=a.id();expenseId=b.id();screen="detail"});else->Account(vm,mode,{mode=it;pref.edit().putString("theme",it).apply()})}
 "group"->if(g!=null)GroupScreen(g,{expenseId=it.id();screen="detail"},{screen="totals"},{screen="groupSettings"},vm)
 "expense"->ExpenseEditor(vm.groups,g,editing,vm.busy){circle,body->vm.mutate(path(circle)+"/expenses"+(editing?.let{"/"+it.id()}?:""),if(editing==null)"POST" else "PUT",body){groupId=circle.id();screen="group";expenseId=null}}
 "detail"->if(g!=null&&editing!=null)ExpenseDetail(g,editing,vm,{screen="expense"},{screen="group";expenseId=null})
 "create"->CreateCircle(vm,editGroup=="direct"){screen="home";tab=0;editGroup=null}
 "groupSettings"->if(g!=null)GroupSettings(g,vm,{screen="member"},{screen="home";groupId=null})
 "member"->if(g!=null)MemberEditor(g,vm){screen="groupSettings"}
 "totals"->if(g!=null)Totals(g)
 }
 }
 if(vm.busy&&vm.data!=null)LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
 }
 }
 vm.error?.let{err->AlertDialog(onDismissRequest={vm.dismissError()},title={Text("Couldn't complete request")},text={Text(err)},confirmButton={TextButton(onClick={vm.dismissError()}){Text("OK")}})}
 }
}
@Composable private fun Login(vm:AppModel){var email by remember{mutableStateOf("")};var pw by remember{mutableStateOf("")}
 Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(28.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
 Spacer(Modifier.height(55.dp));Surface(color=Mint,shape=RoundedCornerShape(25.dp),modifier=Modifier.size(76.dp)){Box(contentAlignment=Alignment.Center){Icon(Icons.Rounded.AccountBalanceWallet,null,tint=Ink,modifier=Modifier.size(40.dp))}}
 Heading("Good times.\nFair shares.","Your private expense space.")
 Field(email,{email=it},"Email address")
 OutlinedTextField(pw,{pw=it},Modifier.fillMaxWidth(),label={Text("Password")},visualTransformation=PasswordVisualTransformation(),singleLine=true,shape=RoundedCornerShape(14.dp))
 Button(onClick={vm.login(email,pw)},enabled=!vm.busy&&email.isNotBlank()&&pw.isNotBlank(),modifier=Modifier.fillMaxWidth().height(54.dp)){Text(if(vm.busy)"Connecting…" else "Sign in")}
 Text("Invite-only accounts · Secure authentication",style=MaterialTheme.typography.bodySmall)
 }}
@Composable private fun Circles(groups:List<JSONObject>,search:String,change:(String)->Unit,open:(JSONObject)->Unit,create:()->Unit){
 var filter by remember{mutableStateOf("All")}
 LazyColumn(contentPadding=PaddingValues(18.dp,8.dp,18.dp,100.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Heading("Your circles","Shared expenses, without the awkward math.")}
 item{val total=groups.sumOf{net(it)};Surface(shape=RoundedCornerShape(26.dp),color=Ink){Column(Modifier.fillMaxWidth().padding(22.dp)){Text("OVERALL BALANCE",color=Color(0xFFB9D4C5),letterSpacing=1.6.sp,fontSize=11.sp);Text(money(total),color=Mint,fontSize=38.sp,fontWeight=FontWeight.Bold);Text(if(total<0)"To pay overall" else if(total>0)"To receive overall" else "You're all square",color=Color.White);HorizontalDivider(Modifier.padding(vertical=14.dp),color=Color(0xFF496659));Row{Column(Modifier.weight(1f)){Text("Get back",color=Color.White,fontSize=12.sp);Text(money(groups.sumOf{maxOf(net(it),0)}),color=Mint,fontWeight=FontWeight.Bold)};Column{Text("To pay",color=Color.White,fontSize=12.sp);Text(money(groups.sumOf{maxOf(-net(it),0)}),color=Color(0xFFFFB89F),fontWeight=FontWeight.Bold)}}}}}
 item{Field(search,change,"Search circles");Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("All","Outstanding","To pay","To receive").forEach{FilterChip(selected=filter==it,onClick={filter=it},label={Text(it)})}}}
 items(groups.filter{it.label().contains(search,true)&&when(filter){"Outstanding"->transfers(it).isNotEmpty();"To pay"->net(it)<0;"To receive"->net(it)>0;else->true}},key={it.id()}){g->Surface(shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth().clickable{open(g)}){Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=RoundedCornerShape(18.dp),modifier=Modifier.size(57.dp)){Box(contentAlignment=Alignment.Center){Icon(groupIcon(g.optString("kind")),null,modifier=Modifier.size(29.dp))}};Column(Modifier.weight(1f)){Text(g.label(),fontSize=17.sp,fontWeight=FontWeight.Bold);Text("${g.activeMembers().size} members · ${kindName(g.optString("kind"))}",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant);Balance(net(g))};Icon(Icons.Rounded.ChevronRight,null)}}}
 item{OutlinedButton(create,Modifier.fillMaxWidth().height(52.dp)){Icon(Icons.Rounded.Add,null);Text("  Create a circle")}}
 }}
@Composable private fun People(groups:List<JSONObject>,search:String,change:(String)->Unit,open:(JSONObject)->Unit,create:()->Unit){
 val people=groups.flatMap{g->g.activeMembers().filter{it.id()!=memberId(g)}.map{m->Triple(m,g,transfers(g).sumOf{t->if(t.from==memberId(g)&&t.to==m.id())-t.amount else if(t.to==memberId(g)&&t.from==m.id())t.amount else 0L})}}.groupBy{it.first.optString("email")}
 LazyColumn(contentPadding=PaddingValues(18.dp,8.dp,18.dp,100.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){item{Heading("People","Balances across your circles");Field(search,change,"Find a friend");TextButton(create){Text("+ Create a one-to-one circle")}}
 items(people.values.filter{it.first().first.label().contains(search,true)}){entries->Panel{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Avatar(entries.first().first.label());Column(Modifier.weight(1f)){Text(entries.first().first.label(),fontWeight=FontWeight.Bold);Balance(entries.sumOf{it.third})}};entries.forEach{(_,g,n)->LabelRow(g.label(),balanceText(n)){open(g)}}}}
 }}
private data class Event(val group:JSONObject,val value:JSONObject,val settlement:Boolean)
private fun events(groups:List<JSONObject>)=groups.flatMap{g->g.objects("expenses").map{Event(g,it,false)}+g.objects("settlements").map{Event(g,it,true)}}.sortedByDescending{it.value.optString("date")}
@Composable private fun EventRow(e:Event,open:()->Unit){val v=e.value;val title=if(e.settlement)e.group.memberName(v.optString("from"))+" paid "+e.group.memberName(v.optString("to")) else v.optString("title")
 Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled=!e.settlement,onClick=open).padding(vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Surface(shape=RoundedCornerShape(13.dp),color=MaterialTheme.colorScheme.surfaceVariant,modifier=Modifier.size(45.dp)){Box(contentAlignment=Alignment.Center){Icon(if(e.settlement)Icons.Rounded.Payments else catIcon(v.optString("category")),null)}};Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold);Text(e.group.label()+" · "+v.optString("date"),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)};Text(money(v.optLong("amount")),fontWeight=FontWeight.Bold)}
}
@Composable private fun ActivityFeed(groups:List<JSONObject>,search:String,change:(String)->Unit,open:(JSONObject,JSONObject)->Unit){LazyColumn(contentPadding=PaddingValues(18.dp,8.dp,18.dp,100.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){item{Heading("Activity","Every expense and payment");Field(search,change,"Search activity")};items(events(groups).filter{it.value.optString("title").contains(search,true)||it.value.optString("date").contains(search,true)||it.group.label().contains(search,true)||it.group.memberName(it.value.optString("from")).contains(search,true)||it.group.memberName(it.value.optString("to")).contains(search,true)}){e->EventRow(e){open(e.group,e.value)};HorizontalDivider()}}}
@Composable private fun ScrollForm(content:@Composable ColumnScope.()->Unit){Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)}
@Composable private fun GroupScreen(g:JSONObject,open:(JSONObject)->Unit,totals:()->Unit,settings:()->Unit,vm:AppModel){
 var settle by remember{mutableStateOf<Transfer?>(null)}
 LazyColumn(contentPadding=PaddingValues(18.dp,8.dp,18.dp,100.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Surface(shape=RoundedCornerShape(25.dp),color=Ink){Column(Modifier.fillMaxWidth().padding(24.dp)){Icon(groupIcon(g.optString("kind")),null,tint=Mint,modifier=Modifier.size(40.dp));Text(g.label(),color=Color.White,fontSize=30.sp,fontWeight=FontWeight.Bold);Text("${g.activeMembers().size} members · ${g.optString("description")}",color=Color(0xFFB9D4C5));Text(balanceText(net(g)),color=if(net(g)<0)Color(0xFFFFB89F) else Mint,fontSize=22.sp,fontWeight=FontWeight.Bold)}}}
 item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(totals,Modifier.weight(1f)){Text("Totals & charts")};OutlinedButton(settings,Modifier.weight(1f)){Text("Settings")}}}
 item{Panel{Text("Balances",fontWeight=FontWeight.Bold);g.objects("members").forEach{m->Row(verticalAlignment=Alignment.CenterVertically){Avatar(m.label());Spacer(Modifier.width(10.dp));Text(m.label(),Modifier.weight(1f));val n=balances(g)[m.id()]?:0;Text(money(n),color=if(n<0)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)}}}}
 item{Panel{Text("Suggested payments",fontWeight=FontWeight.Bold);val list=transfers(g);if(list.isEmpty())Text("Everyone is settled.");list.forEach{t->Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(g.memberName(t.from)+" → "+g.memberName(t.to));Text(money(t.amount),fontWeight=FontWeight.Bold)};if(memberId(g) in listOf(t.from,t.to))TextButton({settle=t}){Text("Record")}}}}}
 item{Text("History",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)}
 items(events(listOf(g))){e->EventRow(e){open(e.value)};HorizontalDivider()}
 }
 settle?.let{t->var amount by remember(t){mutableStateOf(rupees(t.amount))};var date by remember(t){mutableStateOf(now())};var err by remember{mutableStateOf("")};AlertDialog(onDismissRequest={settle=null},title={Text("Record external payment")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(g.memberName(t.from)+" → "+g.memberName(t.to));Field(amount,{amount=it},"Amount (₹)",true);DateField(date){date=it};if(err.isNotEmpty())Text(err,color=MaterialTheme.colorScheme.error)}},confirmButton={Button(onClick={try{val n=paise(amount);require(n in 1..t.amount);LocalDate.parse(date);vm.mutate(path(g)+"/settlements",body=JSONObject().put("from",t.from).put("to",t.to).put("amount",n).put("date",date)){settle=null}}catch(e:Exception){err="Check the amount and date"}},enabled=!vm.busy){Text("Record")}},dismissButton={TextButton({settle=null}){Text("Cancel")}})}
}
@Composable private fun ExpenseEditor(groups:List<JSONObject>,initial:JSONObject?,edit:JSONObject?,busy:Boolean,onSave:(JSONObject,JSONObject)->Unit){
 var gid by remember{mutableStateOf(initial?.id()?:groups.first().id())}
 val g=groups.firstOrNull{it.id()==gid}?:groups.first()
 val members=g.activeMembers()
 var title by remember{mutableStateOf(edit?.optString("title")?:"")}
 var amt by remember{mutableStateOf(edit?.let{rupees(it.optLong("amount"))}?:"")}
 var category by remember{mutableStateOf(edit?.optString("category")?:"Food")}
 var date by remember{mutableStateOf(edit?.optString("date")?:now())}
 var note by remember{mutableStateOf(edit?.optString("note")?:"")}
 var receipt by remember{mutableStateOf(edit?.takeUnless{it.isNull("receipt")}?.optString("receipt"))}
 var payer by remember(gid){mutableStateOf(edit?.optString("payer")?:memberId(g))}
 var multiple by remember(gid){mutableStateOf((edit?.paid()?.size?:0)>1)}
 var paid by remember(gid){mutableStateOf<Map<String, String>>(edit?.paid()?.mapValues{rupees(it.value)}?:emptyMap())}
 var selected by remember(gid){mutableStateOf(edit?.amounts("shares")?.keys?.toSet()?:members.map{it.id()}.toSet())}
 var mode by remember(gid){mutableStateOf(if(edit==null)SplitMode.Equal else SplitMode.Exact)}
 var shares by remember(gid){mutableStateOf<Map<String, String>>(edit?.amounts("shares")?.mapValues{rupees(it.value)}?:emptyMap())}
 var page by remember{mutableStateOf("entry")}
 var err by remember{mutableStateOf("")}
 val ctx=LocalContext.current
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->if(uri!=null){try{val mime=ctx.contentResolver.getType(uri);require(mime in listOf("image/jpeg","image/png","image/webp"));val bytes=ctx.contentResolver.openInputStream(uri)!!.use{val out=java.io.ByteArrayOutputStream();val buf=ByteArray(8192);while(out.size()<=650000){val n=it.read(buf);if(n<0)break;out.write(buf,0,n)};out.toByteArray()};require(bytes.size in 1..650000);receipt="data:"+mime+";base64,"+Base64.encodeToString(bytes,Base64.NO_WRAP);err=""}catch(e:Exception){err="Choose a JPG, PNG or WebP under 650 KB"}}}
 val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()){bitmap->if(bitmap!=null){val out=java.io.ByteArrayOutputStream();bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,85,out);val bytes=out.toByteArray();if(bytes.size<=650000){receipt="data:image/jpeg;base64,"+Base64.encodeToString(bytes,Base64.NO_WRAP);err=""}else err="Captured image exceeds 650 KB"}}
 BackHandler(page!="entry"){page="entry"}
 val total=runCatching{paise(amt)}.getOrDefault(0)
 val preview=runCatching{allocate(total,members.map{it.id()}.filter{it in selected},mode,shares)}.getOrNull()
 val reveal=remember{Animatable(0f)}
 LaunchedEffect(Unit){reveal.animateTo(1f,tween(430,easing=FastOutSlowInEasing))}
 Box(Modifier.fillMaxSize().drawWithContent{val center=Offset(size.width-55.dp.toPx(),size.height-50.dp.toPx());val radius=hypot(size.width.toDouble(),size.height.toDouble()).toFloat()*reveal.value;val p=Path().apply{addOval(androidx.compose.ui.geometry.Rect(center.x-radius,center.y-radius,center.x+radius,center.y+radius))};clipPath(p){this@drawWithContent.drawContent()}}){
 ScrollForm{
 if(page=="entry"){
 Heading("Record the bill","Paid and owed are calculated separately.")
 Panel{Text("TOTAL BILL · INR",fontSize=12.sp,letterSpacing=1.4.sp,color=MaterialTheme.colorScheme.primary);Field(amt,{amt=it},"₹ 0.00",true);Field(title,{title=it},"Description")}
 if(edit==null){Text("Circle",fontWeight=FontWeight.Bold);Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){groups.forEach{FilterChip(gid==it.id(),{gid=it.id()},label={Text(it.label())})}}}
 Panel{LabelRow("Paid by",if(multiple)"Multiple contributors" else g.memberName(payer)){page="payer"};HorizontalDivider();LabelRow("Split",mode.title+" · ${selected.size} people"){page="split"}}
 Text("Category",fontWeight=FontWeight.Bold);Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){categories.forEach{FilterChip(category==it,{category=it},label={Text(it)},leadingIcon={Icon(catIcon(it),null,Modifier.size(16.dp))})}}
 DateField(date){date=it}
 OutlinedTextField(note,{note=it},Modifier.fillMaxWidth(),label={Text("Notes")},minLines=2,shape=RoundedCornerShape(14.dp))
 OutlinedButton({picker.launch("image/*")},Modifier.fillMaxWidth()){Icon(Icons.Rounded.Image,null);Text(if(receipt==null)"  Attach receipt" else "  Replace receipt")}
 OutlinedButton({runCatching{camera.launch(null)}.onFailure{err="No camera application available"}},Modifier.fillMaxWidth()){Icon(Icons.Rounded.PhotoCamera,null);Text("  Take receipt photo")}
 receipt?.let{Receipt(it);TextButton({receipt=null}){Text("Remove receipt")}}
 Button(onClick={try{require(title.trim().isNotBlank()&&title.length<=150){"Enter a description"};LocalDate.parse(date);val owed=allocate(total,members.map{it.id()}.filter{it in selected},mode,shares);val payments=if(multiple)members.associate{it.id() to paise(paid[it.id()]?.ifBlank{"0"}?:"0")}.also{require(it.values.all{n->n>=0}&&it.values.sum()==total){"Contributions must equal the bill"}}.filterValues{it>0} else mapOf(payer to total);require(payments.isNotEmpty()&&payments.keys.all{k->members.any{it.id()==k}});val body=JSONObject().put("title",title.trim()).put("amount",total).put("payer",payments.keys.first()).put("payments",if(multiple)JSONObject(payments) else JSONObject.NULL).put("shares",JSONObject(owed)).put("category",category).put("date",date).put("note",note).put("receipt",receipt?:JSONObject.NULL);onSave(g,body)}catch(e:Exception){err=e.message?:"Check expense details"}},enabled=!busy,modifier=Modifier.fillMaxWidth().height(54.dp)){Text("Save expense");Spacer(Modifier.width(8.dp));Icon(Icons.Rounded.Check,null)}
 }else if(page=="payer"){
 Heading("Who paid?","Contributions must add up to "+money(total))
 Row(verticalAlignment=Alignment.CenterVertically){Text("Multiple people",Modifier.weight(1f));Switch(multiple,{multiple=it})}
 members.forEach{m->Panel{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){Avatar(m.label());Text(m.label(),Modifier.weight(1f));if(multiple)Field(paid[m.id()]?:"",{paid=paid+(m.id() to it)},"₹",true,Modifier.width(112.dp)) else RadioButton(payer==m.id(),{payer=m.id()})}}}
 Button({page="entry";err=""},Modifier.fillMaxWidth()){Text("Apply payers")}
 }else{
 Heading("Split the expense","Choose who owes what")
 Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){SplitMode.entries.forEach{FilterChip(mode==it,{mode=it;shares=emptyMap()},label={Text(it.title)})}}
 Panel{Text("Bill total",fontSize=13.sp);Text(money(total),fontSize=28.sp,fontWeight=FontWeight.Bold);Text(when(mode){SplitMode.Equal->"Everyone selected owes an equal share";SplitMode.Exact->"Enter exact owed amounts";SplitMode.Percent->"Percentages must total 100";SplitMode.Shares->"Enter relative weights";SplitMode.Adjustment->"Extras first; remaining amount split equally"})}
 Row(verticalAlignment=Alignment.CenterVertically){Text("Select everyone",Modifier.weight(1f));Checkbox(selected.size==members.size,{selected=if(it)members.map{m->m.id()}.toSet() else emptySet()})}
 members.forEach{m->Panel{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Avatar(m.label());Column(Modifier.weight(1f)){Text(m.label());preview?.get(m.id())?.let{Text(money(it),color=MaterialTheme.colorScheme.primary)}};if(mode!=SplitMode.Equal&&m.id() in selected)Field(shares[m.id()]?:"",{shares=shares+(m.id() to it)},if(mode==SplitMode.Percent)"%" else if(mode==SplitMode.Shares)"Weight" else "₹",true,Modifier.width(95.dp));Checkbox(m.id() in selected,{selected=if(it)selected+m.id() else selected-m.id()})}}}
 Button({if(preview==null)err="Set a valid amount and shares" else{page="entry";err=""}},Modifier.fillMaxWidth()){Text("Apply split")}
 }
 if(err.isNotBlank())Text(err,color=MaterialTheme.colorScheme.error)
 Spacer(Modifier.height(16.dp))
 }
 }
}
@Composable private fun Receipt(data:String){val bitmap=remember(data){runCatching{val b=Base64.decode(data.substringAfter(","),Base64.DEFAULT);val opts=BitmapFactory.Options().apply{inSampleSize=2};BitmapFactory.decodeByteArray(b,0,b.size,opts)?.asImageBitmap()}.getOrNull()};bitmap?.let{Image(it,"Receipt",Modifier.fillMaxWidth().heightIn(max=280.dp).clip(RoundedCornerShape(16.dp)))}}
@Composable private fun ExpenseDetail(g:JSONObject,e:JSONObject,vm:AppModel,edit:()->Unit,close:()->Unit){
 var comment by remember{mutableStateOf("")};var confirm by remember{mutableStateOf(false)}
 ScrollForm{Heading(e.optString("title"),e.optString("date")+" · "+g.label());Panel{Icon(catIcon(e.optString("category")),null,modifier=Modifier.size(34.dp));Text(money(e.optLong("amount")),fontSize=36.sp,fontWeight=FontWeight.Bold);Text(e.optString("category"))}
 Panel{Text("Contributions",fontWeight=FontWeight.Bold);e.paid().forEach{(id,n)->Row{Text(g.memberName(id),Modifier.weight(1f));Text(money(n))}};HorizontalDivider();Text("Owed shares",fontWeight=FontWeight.Bold);e.amounts("shares").forEach{(id,n)->Row{Text(g.memberName(id),Modifier.weight(1f));Text(money(n))}}}
 if(e.optString("note").isNotBlank())Panel{Text("Notes",fontWeight=FontWeight.Bold);Text(e.optString("note"))}
 if(!e.isNull("receipt")&&e.optString("receipt").startsWith("data:image/"))Receipt(e.optString("receipt"))
 Panel{Text("Conversation",fontWeight=FontWeight.Bold);e.objects("comments").forEach{c->Text(g.memberName(c.optString("author")),fontWeight=FontWeight.SemiBold);Text(c.optString("text"));HorizontalDivider()};OutlinedTextField(comment,{comment=it},Modifier.fillMaxWidth(),label={Text("Add comment")});Button({vm.mutate(path(g)+"/expenses/"+e.id()+"/comments",body=JSONObject().put("text",comment.trim())){comment=""}},enabled=comment.isNotBlank()&&!vm.busy){Text("Post")}}
 if(e.optString("createdBy")==vm.user.optString("id")){OutlinedButton(edit,Modifier.fillMaxWidth()){Text("Edit expense")};TextButton({confirm=true},Modifier.fillMaxWidth()){Text("Delete expense",color=MaterialTheme.colorScheme.error)}}
 }
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Delete expense?")},text={Text("This changes shared balances for the entire circle.")},confirmButton={TextButton({vm.mutate(path(g)+"/expenses/"+e.id(),"DELETE"){confirm=false;close()}},enabled=!vm.busy){Text("Delete")}},dismissButton={TextButton({confirm=false}){Text("Cancel")}})
}
@Composable private fun CreateCircle(vm:AppModel,direct:Boolean,done:()->Unit){
 var name by remember{mutableStateOf("")};var description by remember{mutableStateOf("")};var kind by remember{mutableStateOf(if(direct)"direct" else "other")};var people by remember{mutableStateOf(listOf<Pair<String,String>>())};var person by remember{mutableStateOf("")};var email by remember{mutableStateOf("")}
 ScrollForm{Heading("Make a circle","A place for shared costs.");Field(name,{name=it},"Circle name");Field(description,{description=it},"Description")
 Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){kinds.forEach{FilterChip(kind==it,{kind=it},label={Text(kindName(it))})}}
 Panel{Text("Invite approved members",fontWeight=FontWeight.Bold);people.forEachIndexed{i,p->Row{Text(p.first+" · "+p.second,Modifier.weight(1f));TextButton({people=people.filterIndexed{index,_->index!=i}}){Text("Remove")}}};Field(person,{person=it},"Name");Field(email,{email=it},"Email");OutlinedButton({people=people+(person.trim() to email.trim());person="";email=""},enabled=person.isNotBlank()&&email.contains("@")){Text("Add person")}}
 Button({val arr=JSONArray();people.forEach{arr.put(JSONObject().put("name",it.first).put("email",it.second))};vm.mutate("/api/groups",body=JSONObject().put("name",name.trim()).put("description",description).put("kind",kind).put("members",arr),onDone=done)},enabled=name.isNotBlank()&&!vm.busy&&(kind!="direct"||people.size==1),modifier=Modifier.fillMaxWidth()){Text("Create circle")}
 }}
@Composable private fun MemberEditor(g:JSONObject,vm:AppModel,done:()->Unit){var name by remember{mutableStateOf("")};var email by remember{mutableStateOf("")};ScrollForm{Heading("Add a person","Use an approved email.");Field(name,{name=it},"Name");Field(email,{email=it},"Email");Button({vm.mutate(path(g)+"/members",body=JSONObject().put("name",name.trim()).put("email",email.trim()),onDone=done)},enabled=name.isNotBlank()&&email.contains("@")&&!vm.busy,modifier=Modifier.fillMaxWidth()){Text("Add member")}}}
@Composable private fun GroupSettings(g:JSONObject,vm:AppModel,member:()->Unit,done:()->Unit){
 var name by remember{mutableStateOf(g.label())};var description by remember{mutableStateOf(g.optString("description"))};var kind by remember{mutableStateOf(g.optString("kind","other"))};var note by remember{mutableStateOf(g.optString("note"))};var simplify by remember{mutableStateOf(g.optBoolean("simplify",true))};var confirm by remember{mutableStateOf(false)}
 val owner=g.optString("ownerId")==vm.user.optString("id")
 val ctx=LocalContext.current
 ScrollForm{Heading(g.label(),"Circle preferences and members")
 if(owner){Field(name,{name=it},"Circle name");Field(description,{description=it},"Description");if(kind!="direct")Row(Modifier.horizontalScroll(rememberScrollState())){kinds.filter{it!="direct"}.forEach{FilterChip(kind==it,{kind=it},label={Text(kindName(it))})}}}
 Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Simplify group debts",fontWeight=FontWeight.Bold);Text("Reduce the number of payments",fontSize=12.sp)};Switch(simplify,{simplify=it},enabled=owner&&g.objects("settlements").isEmpty())};OutlinedTextField(note,{note=it},Modifier.fillMaxWidth(),label={Text("Shared whiteboard")},enabled=owner,minLines=3)}
 if(owner)Button({vm.mutate(path(g)+"/settings","PUT",JSONObject().put("name",name.trim()).put("description",description).put("kind",kind).put("note",note).put("simplify",simplify))},enabled=!vm.busy&&name.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("Save changes")}
 Panel{Text("Members",fontWeight=FontWeight.Bold);g.objects("members").forEach{m->Row(verticalAlignment=Alignment.CenterVertically){Avatar(m.label());Column(Modifier.padding(start=10.dp).weight(1f)){Text(m.label());Text(m.optString("email")+(if(m.optBoolean("inactive"))" · Left" else ""),fontSize=12.sp)}}};if(owner&&kind!="direct")TextButton(member){Text("+ Add member")}}
 TextButton({val intent=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"SplitMate circle: "+g.label()+"\nCircle ID: "+g.id());ctx.startActivity(Intent.createChooser(intent,"Share circle details"))}){Text("Share circle details")}
 TextButton({confirm=true}){Text(if(owner)"Delete settled circle" else "Leave circle",color=MaterialTheme.colorScheme.error)}
 }
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(if(owner)"Delete circle?" else "Leave circle?")},text={Text("Outstanding balances must be settled first.")},confirmButton={TextButton({vm.mutate(path(g)+(if(owner)"" else "/leave"),if(owner)"DELETE" else "POST"){confirm=false;done()}},enabled=!vm.busy){Text("Confirm")}},dismissButton={TextButton({confirm=false}){Text("Cancel")}})
}
@Composable private fun Totals(g:JSONObject){
 val expenses=g.objects("expenses");val total=expenses.sumOf{it.optLong("amount")};val ctx=LocalContext.current
 val csv=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->if(uri!=null)runCatching{ctx.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use{w->fun escape(s:String):String { val safe=if(s.firstOrNull() in listOf('=','+','-','@')) "'"+s else s;return "\""+safe.replace("\"","\"\"")+"\"" };w.write("Date,Description,Amount INR,Category\n");expenses.forEach{e->w.write(listOf(e.optString("date"),e.optString("title"),rupees(e.optLong("amount")),e.optString("category")).joinToString(","){escape(it)}+"\n")}}}}
 ScrollForm{Heading("Spending breakdown",g.label());Panel{Text("Total spent",fontSize=13.sp);Text(money(total),fontSize=36.sp,fontWeight=FontWeight.Bold);Text("${expenses.size} expenses")}
 Panel{categories.forEach{c->val n=expenses.filter{it.optString("category")==c}.sumOf{it.optLong("amount")};Row{Text(c,Modifier.weight(1f));Text(money(n))};LinearProgressIndicator(progress={if(total>0)n.toFloat()/total else 0f},modifier=Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)))}}
 Panel{Text("Member totals",fontWeight=FontWeight.Bold);g.objects("members").forEach{m->val paid=expenses.sumOf{it.paid()[m.id()]?:0};val owed=expenses.sumOf{it.amounts("shares")[m.id()]?:0};Row(verticalAlignment=Alignment.CenterVertically){Avatar(m.label());Column(Modifier.padding(start=10.dp)){Text(m.label(),fontWeight=FontWeight.SemiBold);Text("Paid ${money(paid)} · Owed ${money(owed)}",fontSize=12.sp)}}}}
 OutlinedButton({csv.launch("splitmate-circle.csv")},Modifier.fillMaxWidth()){Icon(Icons.Rounded.Download,null);Text(" Export expenses CSV")}
 }}
@Composable private fun Account(vm:AppModel,theme:String,onTheme:(String)->Unit){
 var name by remember(vm.user.optString("name")){mutableStateOf(vm.user.optString("name"))};var password by remember{mutableStateOf("")};var showPassword by remember{mutableStateOf(false)};val ctx=LocalContext.current
 val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->if(uri!=null)runCatching{ctx.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use{it.write(vm.data?.toString(2)?:"{}")}}}
 ScrollForm{Heading("Account","Your SplitMate profile")
 Panel{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Avatar(vm.user.optString("name"));Column{Text(vm.user.optString("name"),fontWeight=FontWeight.Bold);Text(vm.user.optString("email"),fontSize=12.sp)}};Field(name,{name=it},"Display name");Button({vm.account(JSONObject().put("data",JSONObject().put("display_name",name.trim())))},enabled=name.isNotBlank()&&!vm.busy){Text("Save name")}}
 Panel{Text("Appearance",fontWeight=FontWeight.Bold);Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("System","Light","Dark").forEach{FilterChip(theme==it,{onTheme(it)},label={Text(it)})}}}
 Panel{LabelRow("Password","Change your sign-in password"){showPassword=true};LabelRow("Export data","Save a JSON backup"){export.launch("splitmate-backup.json")};LabelRow("Refresh","Fetch latest shared balances"){vm.refresh()};TextButton({vm.logout()}){Text("Sign out")};Text("SplitMate 3.1 · Native Android",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
 }
 if(showPassword)AlertDialog(onDismissRequest={showPassword=false;password=""},title={Text("Change password")},text={OutlinedTextField(password,{password=it},label={Text("New password")},visualTransformation=PasswordVisualTransformation())},confirmButton={Button({vm.account(JSONObject().put("password",password));showPassword=false;password=""},enabled=password.length>=12&&!vm.busy){Text("Update")}},dismissButton={TextButton({showPassword=false;password=""}){Text("Cancel")}})
}
