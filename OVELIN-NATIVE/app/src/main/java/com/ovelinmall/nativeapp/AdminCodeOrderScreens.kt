package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val adminBg = Color(0xFFF8F5F8)
private val adminPink = Color(0xFFE83E83)
private data class CodeProduct(val id:Int,val name:String,val category:String,val platform:String,val quantity:String,val active:Boolean)
private data class CodeStat(val productId:Int,val available:Int,val sold:Int,val reserved:Int)
private data class CodeItem(val id:Int,val code:String,val status:String,val note:String)
private data class AdminOrder(val id:Int,val username:String,val productName:String,val finalPrice:String,val targetInfo:String,val status:String,val proofUrl:String)

private fun JSONObject.toCodeProduct()=CodeProduct(optInt("id"),optString("name"),optString("category"),optString("platform"),optString("quantity"),optBoolean("active",true))
private fun JSONObject.toCodeStat()=CodeStat(optInt("productId"),optInt("available"),optInt("sold"),optInt("reserved"))
private fun JSONArray.codeProducts()=(0 until length()).mapNotNull{runCatching{getJSONObject(it).toCodeProduct()}.getOrNull()}
private fun JSONArray.codeStats()=(0 until length()).mapNotNull{runCatching{getJSONObject(it).toCodeStat()}.getOrNull()}

@Composable private fun AdminFrame(title:String,subtitle:String,onNavigate:(String)->Unit,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxSize().background(adminBg).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(BrushAdmin).padding(horizontal=18.dp, vertical=20.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                Column { T("OVELIN MALL · ADMIN",10f,800,Color.White.copy(.8f)); T(title,23f,900,Color.White); if(subtitle.isNotBlank())T(subtitle,11f,500,Color.White.copy(.85f)) }
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(.18f)).clickable{onNavigate("/admin")}.padding(horizontal=13.dp,vertical=9.dp)){T("الرئيسية",11f,800,Color.White)}
            }
        }
        Column(Modifier.padding(16.dp),content=content)
    }
}
private val BrushAdmin get() = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF7B1748),Color(0xFFE83E83),Color(0xFF40122C)))

@Composable fun AdminHomeScreen(onNavigate:(String)->Unit){
    var authorized by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit){ authorized=runCatching{Api.getJson("/api/admin/stats");true}.getOrDefault(false) }
    AdminFrame("لوحة الإدارة","إدارة المتجر والطلبات والأكواد",onNavigate){
        when(authorized){null->T("جارٍ التحقق من صلاحية الإدارة…",13f,700,Th.OnSurfaceMuted);false->{T("يلزم تسجيل دخول الإدارة أولاً",14f,800,Color(0xFF9F174D));AdminAction("تسجيل دخول الإدارة","/admin/login",onNavigate)};true->{
            T("إدارة الطلبات والأكواد",15f,900,Color(0xFF55152F));Spacer(Modifier.height(10.dp))
            AdminAction("استقبال الطلبات ومتابعتها","/admin/orders",onNavigate)
            AdminAction("Code Mate · مخزون أكواد الألعاب","/admin/codes",onNavigate)
            AdminAction("إدارة دعم العملاء","/admin/support",onNavigate)
            AdminAction("التحليلات والإحصائيات","/admin/analytics",onNavigate)
            AdminAction("المنتجات والخدمات","/admin/products",onNavigate)
            AdminAction("طرق الدفع","/admin/payment-methods",onNavigate)
            AdminAction("الأرباح","/admin/profits",onNavigate)
        }}
    }
}
@Composable private fun AdminAction(label:String,path:String,onNavigate:(String)->Unit){Row(Modifier.fillMaxWidth().padding(bottom=9.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable{onNavigate(path)}.padding(16.dp),verticalAlignment=Alignment.CenterVertically){T("✦",18f,900,adminPink);Spacer(Modifier.width(12.dp));T(label,13f,800,Color(0xFF55152F));Spacer(Modifier.weight(1f));T("←",17f,900,adminPink)}}

@Composable fun AdminCodesScreen(onNavigate:(String)->Unit){
    val scope= rememberCoroutineScope(); var products by remember{mutableStateOf<List<CodeProduct>>(emptyList())};var stats by remember{mutableStateOf<List<CodeStat>>(emptyList())};var selected by remember{mutableStateOf<CodeProduct?>(null)};var codes by remember{mutableStateOf<List<CodeItem>>(emptyList())};var bulk by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};var search by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var message by remember{mutableStateOf("")};var authorized by remember{mutableStateOf<Boolean?>(null)}
    fun refresh(){scope.launch{busy=true;runCatching{Api.getArray("/api/admin/products").codeProducts()}.onSuccess{products=it}.onFailure{message=it.message?:"تعذر تحميل المنتجات"};runCatching{Api.getArray("/api/admin/codes/stats").codeStats()}.onSuccess{stats=it};selected?.let{p->runCatching{Api.getArray("/api/admin/products/${p.id}/codes").let{a->(0 until a.length()).map{a.getJSONObject(it)}.map{CodeItem(it.optInt("id"),it.optString("code"),it.optString("status"),it.optString("note"))}}}.onSuccess{codes=it}};busy=false}}
    LaunchedEffect(Unit){authorized=runCatching{Api.getJson("/api/admin/stats");true}.getOrDefault(false);if(authorized==true)refresh()}
    AdminFrame("Code Mate","إضافة الأكواد الجاهزة للألعاب وإدارة المخزون",onNavigate){
        if(authorized==null)T("جارٍ التحقق من صلاحية الإدارة…",12f,700,Th.OnSurfaceMuted)
        else if(authorized==false){T("انتهت جلسة الإدارة أو لم يتم تسجيل الدخول",13f,800,Color(0xFF9F174D));AdminAction("الانتقال لتسجيل دخول الإدارة","/admin/login",onNavigate)}
        else {
            val available=stats.sumOf{it.available};val sold=stats.sumOf{it.sold};Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                AdminMetric("متاح للبيع",available.toString(),Color(0xFF13865B),Modifier.weight(1f));AdminMetric("تم بيعه",sold.toString(),adminPink,Modifier.weight(1f))}
            Spacer(Modifier.height(14.dp));AdminField(search,{search=it},"ابحث عن المنتج أو اللعبة")
            products.filter{(it.category=="game_cards" || it.platform.contains("pubg",true)||it.platform.contains("fire",true))&&(search.isBlank()||it.name.contains(search,true)||it.platform.contains(search,true))}.forEach{p->
                val st=stats.firstOrNull{it.productId==p.id};Row(Modifier.fillMaxWidth().padding(vertical=5.dp).clip(RoundedCornerShape(15.dp)).background(Color.White).clickable{selected=p;scope.launch{runCatching{Api.getArray("/api/admin/products/${p.id}/codes")}.onSuccess{a->codes=(0 until a.length()).map{a.getJSONObject(it)}.map{CodeItem(it.optInt("id"),it.optString("code"),it.optString("status"),it.optString("note"))}}.onFailure{message=it.message?:"تعذر تحميل الأكواد"}}}.padding(13.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){T(p.name,13f,900,Color(0xFF55152F));T("${p.platform} · ${p.quantity}",10f,600,Color.Gray)};T("متاح ${st?.available?:0}  •  مباع ${st?.sold?:0}",10f,800,adminPink)}
            }
            selected?.let{p->
                Spacer(Modifier.height(12.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){T("إضافة أكواد · ${p.name}",15f,900,Color(0xFF55152F));TextButton(onClick={selected=null;codes=emptyList()}){Text("إغلاق")}}
                AdminField(note,{note=it},"ملاحظة اختيارية")
                Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).border(1.dp,Color(0xFFF0B7D0),RoundedCornerShape(14.dp)).padding(12.dp)){BasicTextField(bulk,{bulk=it},Modifier.fillMaxSize(),textStyle=androidx.compose.ui.text.TextStyle(color=Color(0xFF55152F),fontSize=12.sp),decorationBox={inner->Box{if(bulk.isEmpty())T("ألصق الأكواد هنا، كود في كل سطر أو افصل بينها بفواصل أو مسافات",11f,500,Color.Gray);inner()}})}
                AdminButton("إضافة الأكواد إلى المخزون",busy||bulk.isBlank()){scope.launch{busy=true;runCatching{Api.postJson("/api/admin/products/${p.id}/codes",JSONObject().put("codes",bulk).put("note",note))}.onSuccess{message="تمت إضافة ${it.optInt("added")} كود";bulk="";note="";refresh()}.onFailure{message=it.message?:"فشلت الإضافة"};busy=false}}
                if(message.isNotBlank())T(message,11f,700,adminPink,Modifier.padding(vertical=8.dp))
                T("الأكواد المسجلة (${codes.size})",14f,900,Color(0xFF55152F),Modifier.padding(vertical=8.dp))
                codes.take(100).forEach{c->Row(Modifier.fillMaxWidth().padding(vertical=4.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(10.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){T(c.code,11f,800,Color(0xFF55152F));T(c.status,9f,600,Color.Gray)};if(c.status!="sold")TextButton(onClick={scope.launch{runCatching{Api.delete("/api/admin/codes/${c.id}")}.onSuccess{message="تم حذف الكود";refresh()}.onFailure{message=it.message?:"فشل الحذف"}}}){Text("حذف",color=Color(0xFFB42348))}}}
            }
            if(message.isNotBlank()&&selected==null)T(message,11f,700,adminPink,Modifier.padding(top=8.dp))
            TextButton(onClick={refresh()}){Text(if(busy)"جارٍ التحديث…" else "تحديث البيانات",color=adminPink)}
        }
    }
}

@Composable fun AdminOrdersScreen(onNavigate:(String)->Unit){
    val scope= rememberCoroutineScope();var orders by remember{mutableStateOf<List<AdminOrder>>(emptyList())};var loading by remember{mutableStateOf(true)};var message by remember{mutableStateOf("")};var filter by remember{mutableStateOf("all")};var authorized by remember{mutableStateOf<Boolean?>(null)}
    fun load(){scope.launch{loading=true;runCatching{Api.getArray("/api/admin/orders").let{a->(0 until a.length()).map{a.getJSONObject(it)}.map{AdminOrder(it.optInt("id"),it.optString("username"),it.optString("productName"),it.optString("finalPrice"),it.optString("targetInfo"),it.optString("status"),it.optString("proofUrl"))}}}.onSuccess{orders=it}.onFailure{message=it.message?:"تعذر تحميل الطلبات"};loading=false}}
    LaunchedEffect(Unit){authorized=runCatching{Api.getJson("/api/admin/stats");true}.getOrDefault(false);if(authorized==true)load()}
    AdminFrame("استقبال الطلبات","عرض الطلبات الواردة وتحديث حالتها",onNavigate){
        if(authorized==false){T("يلزم تسجيل دخول الإدارة",13f,800,Color(0xFF9F174D));AdminAction("تسجيل الدخول","/admin/login",onNavigate)}
        else if(authorized==null||loading)T("جارٍ تحميل الطلبات…",12f,700,Color.Gray)
        else {
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("all" to "الكل","pending" to "معلقة","processing" to "قيد التنفيذ","completed" to "مكتملة").forEach{(key,label)->FilterChip(selected=filter==key,onClick={filter=key},label={Text(label,fontSize=10.sp)})}}
            val visible=orders.filter{filter=="all"||it.status==filter}
            if(visible.isEmpty())T("لا توجد طلبات في هذا التصنيف",13f,700,Color.Gray,Modifier.padding(vertical=24.dp))
            visible.forEach{o->Column(Modifier.fillMaxWidth().padding(vertical=6.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(14.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){T("طلب #${o.id}",14f,900,Color(0xFF55152F));Spacer(Modifier.weight(1f));T(o.status,10f,800,adminPink)}
                T(o.productName,13f,800,Color(0xFF55152F),Modifier.padding(top=5.dp));T("العميل: ${o.username} · المبلغ: ${o.finalPrice}",10f,600,Color.Gray);if(o.targetInfo.isNotBlank())T("بيانات الشحن: ${o.targetInfo}",10f,600,Color.DarkGray,Modifier.padding(top=4.dp));if(o.proofUrl.isNotBlank())T("إيصال الدفع مرفق",10f,700,Color(0xFF13865B),Modifier.padding(top=4.dp))
                Spacer(Modifier.height(8.dp));Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("processing" to "بدء التنفيذ","completed" to "مكتمل","rejected" to "رفض").forEach{(status,label)->Button(onClick={scope.launch{runCatching{Api.patch("/api/admin/orders/${o.id}",JSONObject().put("status",status))}.onSuccess{message="تم تحديث الطلب #${o.id}";load()}.onFailure{message=it.message?:"فشل تحديث الطلب"}}},contentPadding=PaddingValues(horizontal=9.dp,vertical=4.dp),colors=ButtonDefaults.buttonColors(containerColor=if(status=="rejected")Color(0xFFB42348) else adminPink)){Text(label,fontSize=9.sp)}}}
            }}
            if(message.isNotBlank())T(message,11f,700,adminPink,Modifier.padding(top=8.dp));TextButton(onClick={load()}){Text("تحديث الطلبات",color=adminPink)}
        }
    }
}

@Composable fun MyCodesScreen(onNavigate:(String)->Unit){
    var items by remember{mutableStateOf<List<JSONObject>>(emptyList())};var loading by remember{mutableStateOf(true)};var error by remember{mutableStateOf("")}
    LaunchedEffect(Unit){runCatching{Api.getArray("/api/my-codes").let{a->(0 until a.length()).map{a.getJSONObject(it)}}}.onSuccess{items=it}.onFailure{error=it.message?:"سجل الدخول لعرض أكوادك"};loading=false}
    Column(Modifier.fillMaxSize().background(Th.Page).verticalScroll(rememberScrollState())){
        Column(Modifier.fillMaxWidth().background(rubyBrush()).padding(20.dp)){T("أكواد الألعاب الخاصة بي",22f,900,Color.White);T("أكواد التفعيل التي حصلت عليها بعد الشراء",11f,600,Color.White.copy(.8f))}
        Column(Modifier.padding(16.dp)){if(loading)T("جارٍ تحميل الأكواد…",12f,700,Th.OnSurfaceMuted) else if(error.isNotBlank())T(error,12f,700,Th.OnSurfaceMuted) else if(items.isEmpty())T("لا توجد أكواد مشتراة حتى الآن",13f,700,Th.OnSurfaceMuted) else items.forEach{c->Column(Modifier.fillMaxWidth().padding(bottom=12.dp).clip(RoundedCornerShape(18.dp)).background(Th.Surface).padding(14.dp)){T(c.optString("productName","منتج"),13f,900,Th.Text);T(c.optString("productQuantity"),10f,600,Th.TextMuted);Spacer(Modifier.height(8.dp));Text(c.optString("code"),Modifier.fillMaxWidth().background(Color(0xFF123D35),RoundedCornerShape(10.dp)).padding(12.dp),color=Color(0xFFB7F7D9),textAlign=TextAlign.Center,fontWeight=FontWeight.Bold);T("طلب #${c.optInt("orderId")}",9f,600,Th.TextMuted)}};TextButton(onClick={onNavigate("/account")}){Text("العودة إلى حسابي",color=Th.Pink)}}
    }
}

@Composable private fun AdminMetric(label:String,value:String,color:Color,modifier:Modifier=Modifier){Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp)){T(label,10f,700,Color.Gray);T(value,24f,900,color)}}
@Composable private fun AdminField(value:String,onChange:(String)->Unit,hint:String){Box(Modifier.fillMaxWidth().padding(vertical=6.dp).clip(RoundedCornerShape(13.dp)).background(Color.White).border(1.dp,Color(0xFFF0B7D0),RoundedCornerShape(13.dp)).padding(13.dp)){BasicTextField(value,onChange,Modifier.fillMaxWidth(),textStyle=androidx.compose.ui.text.TextStyle(color=Color(0xFF55152F),fontSize=12.sp),decorationBox={inner->Box{if(value.isEmpty())T(hint,11f,500,Color.Gray);inner()}})}}
@Composable private fun AdminButton(label:String,disabled:Boolean,onClick:()->Unit){Button(onClick=onClick,enabled=!disabled,modifier=Modifier.fillMaxWidth().padding(top=8.dp),shape=RoundedCornerShape(13.dp),colors=ButtonDefaults.buttonColors(containerColor=adminPink)){Text(label,fontSize=12.sp,fontWeight=FontWeight.Bold)}}

@Composable fun AdminLoginPlaceholder(onNavigate:(String)->Unit){
    var status by remember{mutableStateOf("جارٍ التحقق من صلاحية الإدارة…")}
    LaunchedEffect(Unit){runCatching{Api.postJson("/api/admin/auto-login",JSONObject())}.onSuccess{onNavigate("/admin")}.onFailure{status="الدخول إلى لوحة الإدارة يتطلب جلسة مالك المتجر. سجّل الدخول أولاً."}}
    Column(Modifier.fillMaxSize().background(adminBg).padding(24.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){T("OVELIN ADMIN",20f,900,adminPink);T(status,12f,700,Color(0xFF55152F),Modifier.padding(16.dp),align=TextAlign.Center);Button(onClick={onNavigate("/login")}){Text("تسجيل الدخول إلى حساب المتجر")}}
}
