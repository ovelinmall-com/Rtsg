package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

private data class StoreProduct(
    val id:Int, val name:String, val description:String, val category:String, val platform:String,
    val price:Double, val oldPrice:Double?, val image:String?, val quantity:String?, val badge:String?, val delivery:String?
)
private fun JSONObject.toStoreProduct() = StoreProduct(
    optInt("id"), optString("name"), optString("description"), optString("category"), optString("platform"),
    optDouble("price"), if (isNull("oldPrice")) null else optDouble("oldPrice"), optString("imageUrl").takeIf { it.isNotBlank() && it!="null" }?.let { if (it.startsWith("http")) it else Api.BASE + if (it.startsWith("/")) it else "/$it" },
    optString("quantity").takeIf { it.isNotBlank() && it!="null" }, optString("badge").takeIf { it.isNotBlank() && it!="null" }, optString("deliveryTime").takeIf { it.isNotBlank() && it!="null" }
)
private fun JSONArray.toProducts(): List<StoreProduct> = (0 until length()).mapNotNull { i -> runCatching { getJSONObject(i).toStoreProduct() }.getOrNull() }
private val storePink = Color(0xFFE83E83)
private val storeInk = Color(0xFF55152F)
private val gameNames = mapOf("pubg" to "PUBG Mobile", "free-fire" to "Free Fire", "cod" to "Call of Duty", "clash-of-clans" to "Clash of Clans", "clash-royale" to "Clash Royale", "mobile-legends" to "Mobile Legends", "genshin-impact" to "Genshin Impact", "fc-mobile" to "EA FC Mobile", "fortnite" to "Fortnite", "valorant" to "Valorant", "brawl-stars" to "Brawl Stars", "honor-of-kings" to "Honor of Kings", "stumble-guys" to "Stumble Guys", "roblox" to "Roblox")
private val subscriptionNames = mapOf("netflix" to "Netflix", "shahid-vip" to "Shahid VIP", "spotify" to "Spotify", "youtube-premium" to "YouTube Premium", "chatgpt-plus" to "ChatGPT Plus", "disney-plus" to "Disney+", "apple-music" to "Apple Music", "telegram-premium" to "Telegram Premium", "canva-pro" to "Canva Pro", "amazon-prime" to "Amazon Prime", "microsoft-365" to "Microsoft 365", "anghami" to "Anghami", "osn-plus" to "OSN+")
private val platformNames = mapOf("netflix" to "netflix", "shahid-vip" to "shahid", "spotify" to "spotify", "youtube-premium" to "youtube", "chatgpt-plus" to "openai", "disney-plus" to "disney", "apple-music" to "apple_music", "telegram-premium" to "telegram", "canva-pro" to "canva", "amazon-prime" to "amazon", "microsoft-365" to "microsoft", "anghami" to "anghami", "osn-plus" to "osn", "pubg" to "PUBG Mobile", "free-fire" to "Free Fire", "cod" to "Call of Duty", "clash-of-clans" to "Clash of Clans", "clash-royale" to "Clash Royale", "mobile-legends" to "Mobile Legends", "genshin-impact" to "Genshin Impact", "fc-mobile" to "EA FC Mobile", "fortnite" to "Fortnite", "valorant" to "Valorant", "brawl-stars" to "Brawl Stars", "honor-of-kings" to "Honor of Kings", "stumble-guys" to "Stumble Guys", "roblox" to "Roblox")

@Composable private fun StorePageFrame(title:String, subtitle:String="", onBack:()->Unit, onNavigate:(String)->Unit, content:@Composable ColumnScope.()->Unit) {
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().background(rubyBrush()).padding(horizontal=20.dp, vertical=18.dp)) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.SpaceBetween) {
                        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(.18f)), contentAlignment=Alignment.Center) { T("O",22f,900,Color.White) }
                            Column { T("OVELIN MALL",15f,900,Color.White); T("PREMIUM DIGITAL STORE",8f,600,Color.White.copy(.8f)) }
                        }
                        Box(Modifier.clip(CircleShape).background(Color.White.copy(.18f)).clickable { onBack() }.padding(horizontal=14.dp, vertical=8.dp)) { T("رجوع",11f,800,Color.White) }
                    }
                    Spacer(Modifier.height(18.dp)); T(title,23f,900,Color.White); if(subtitle.isNotBlank()) { Spacer(Modifier.height(4.dp)); T(subtitle,12f,500,Color.White.copy(.8f)) }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical=16.dp), content=content)
            FooterBlock()
        }
        BottomNav("/", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable fun CategoriesScreen(onNavigate:(String)->Unit) {
    val cats = listOf(Triple("خدمات الألعاب","اشحن ألعابك المفضلة بسرعة وأمان","gamepad-2"), Triple("اشتراكات التطبيقات","اشتراكات التطبيقات والمنصات الرقمية","crown"), Triple("بطاقات الهدايا","بطاقات رقمية وخدمات متنوعة","gift"))
    StorePageFrame("جميع الأقسام","اختر القسم الذي يناسبك",{onNavigate("/")},onNavigate) {
        cats.forEachIndexed { i,c ->
            val target = when(i){0->"/category/game_cards";1->"/category/app_subscriptions";else->"/gift-cards"}
            Box(Modifier.fillMaxWidth().padding(bottom=14.dp).height(150.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(0xFF7B123D),Color(0xFFE83E83),Color(0xFF3D1028)))).clickable { onNavigate(target) }.padding(20.dp)) {
                Column(Modifier.align(Alignment.CenterStart)) { T(c.first,20f,900,Color.White); Spacer(Modifier.height(6.dp)); T(c.second,11f,600,Color.White.copy(.85f)); Spacer(Modifier.height(12.dp)); T("استكشف القسم  ←",11f,800,Color.White) }
                Lucide(c.third,34.dp,Color.White.copy(.9f),Modifier.align(Alignment.CenterEnd))
            }
        }
    }
}

@Composable fun CategoryScreen(slug:String,onNavigate:(String)->Unit) {
    val scope= rememberCoroutineScope(); var products by remember(slug){ mutableStateOf<List<StoreProduct>>(emptyList()) }; var loading by remember(slug){mutableStateOf(true)}
    val title=if(slug=="app_subscriptions") "اشتراكات التطبيقات" else if(slug=="game_cards") "خدمات الألعاب" else "الخدمات"
    LaunchedEffect(slug){ loading=true; runCatching { Api.getArray("/api/products?category="+URLEncoder.encode(slug,"UTF-8")) }.onSuccess { products=it.toProducts() }; loading=false }
    StorePageFrame(title,"اختر الخدمة المناسبة لك",{onNavigate("/categories")},onNavigate) {
        if(loading) repeat(4){ Box(Modifier.fillMaxWidth().padding(bottom=12.dp).height(100.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFFFCE7F3))) }
        else if(products.isEmpty()) EmptyCatalog("لا توجد خدمات حالياً","جرّب قسماً آخر أو عُد لاحقاً")
        products.forEach { p -> ProductRow(p){onNavigate("/product/${p.id}")} }
    }
}

@Composable fun GameCatalogScreen(slug:String,onNavigate:(String)->Unit) {
    val isSub=subscriptionNames.containsKey(slug); val name=subscriptionNames[slug]?:gameNames[slug]?:slug
    val platform=platformNames[slug]?:slug
    var products by remember(slug){mutableStateOf<List<StoreProduct>>(emptyList())}; var loading by remember(slug){mutableStateOf(true)}
    LaunchedEffect(slug){ loading=true; runCatching { Api.getArray("/api/products?platform="+URLEncoder.encode(platform,"UTF-8")) }.onSuccess{products=it.toProducts()}; loading=false }
    StorePageFrame(name,if(isSub) "الباقات المتاحة — اختر اشتراكك" else "اختر باقة الشحن المناسبة",{onNavigate("/")},onNavigate) {
        val image=CatalogData.gamesFeatured.plus(CatalogData.gamesExtra).plus(CatalogData.subsFeatured).plus(CatalogData.subsExtra).firstOrNull{it.slug==slug}?.bgImage
        if(image!=null) AsyncImage("file:///android_asset/$image",null,Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(24.dp)),contentScale=ContentScale.Crop)
        Spacer(Modifier.height(18.dp)); Row(verticalAlignment=Alignment.CenterVertically){ Lucide("sparkles",18.dp,storePink); Spacer(Modifier.width(8.dp)); T(if(isSub)"اختر الباقة" else "باقات الشحن",17f,900,storeInk); Spacer(Modifier.weight(1f)); T("اضغط للمتابعة",10f,700,storePink) }
        Spacer(Modifier.height(12.dp))
        if(loading) repeat(4){Box(Modifier.fillMaxWidth().height(88.dp).padding(bottom=10.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFFCE7F3)))}
        else if(products.isEmpty()) EmptyCatalog("لا توجد باقات متاحة حالياً","تابعنا لإضافة باقات قريباً")
        products.forEach { p -> PackageRow(p,isSub){onNavigate("/product/${p.id}")} }
        Spacer(Modifier.height(10.dp)); T("دفع آمن  •  تسليم سريع  •  دعم متواصل",11f,700,Th.OnSurfaceMuted,Modifier.fillMaxWidth(),align=TextAlign.Center)
    }
}

@Composable private fun ProductRow(p:StoreProduct,onClick:()->Unit){
    Row(Modifier.fillMaxWidth().padding(bottom=12.dp).clip(RoundedCornerShape(22.dp)).background(Color.White).border(1.dp,Color(0xFFF9C5DE),RoundedCornerShape(22.dp)).clickable{onClick()}.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFCE7F3)),contentAlignment=Alignment.Center){ if(p.image!=null) AsyncImage(p.image,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop) else T("✦",25f,800,storePink) }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)){ T(p.name,14f,900,storeInk); if(p.description.isNotBlank()) T(p.description,10f,500,Th.OnSurfaceMuted,maxLines=2); if(p.badge!=null) T(p.badge,9f,800,storePink) }
        Column(horizontalAlignment=Alignment.End){ T("$${"%.2f".format(p.price)}",17f,900,storePink); T("USD",9f,700,Th.OnSurfaceMuted) }
    }
}
@Composable private fun PackageRow(p:StoreProduct,isSub:Boolean,onClick:()->Unit){
    Row(Modifier.fillMaxWidth().padding(bottom=11.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).border(1.5.dp,Color(0xFFF8C6DE),RoundedCornerShape(20.dp)).clickable{onClick()}.padding(15.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){ T(p.name,15f,900,storeInk); p.quantity?.let{T(it,11f,700,storePink)}; if(p.description.isNotBlank()) T(p.description,10f,500,Th.OnSurfaceMuted,maxLines=1); Spacer(Modifier.height(8.dp)); Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){ T("⚡ تسليم فوري",9f,700,storePink); T("🔒 ضمان كامل",9f,700,storePink) } }
        Column(horizontalAlignment=Alignment.CenterHorizontally){ p.oldPrice?.let{T("$${"%.0f".format(it)}",9f,500,Th.OnSurfaceMuted)}; T("$${"%.2f".format(p.price)}",22f,900,storePink); T("USD",9f,700,storePink); Spacer(Modifier.height(6.dp)); Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Brush.horizontalGradient(listOf(storePink,Color(0xFFCE286C)))).padding(horizontal=13.dp,vertical=7.dp)){T(if(isSub)"اشتراك" else "اشحن",10f,900,Color.White)} }
    }
}

@Composable fun ProductDetailScreen(id:Int,onNavigate:(String)->Unit){
    val scope = rememberCoroutineScope()
    var product by remember(id){mutableStateOf<StoreProduct?>(null)}
    var loading by remember(id){mutableStateOf(true)}
    var target by remember(id){mutableStateOf("")}
    var notes by remember(id){mutableStateOf("")}
    var addingCart by remember(id){mutableStateOf(false)}
    var ordering by remember(id){mutableStateOf(false)}
    var notice by remember(id){mutableStateOf("")}
    var error by remember(id){mutableStateOf("")}
    LaunchedEffect(id){loading=true;runCatching{Api.getJson("/api/products/$id")}.onSuccess{product=it.toStoreProduct()}.onFailure{error=it.message ?: "تعذر تحميل الخدمة"};loading=false}
    StorePageFrame("تفاصيل الخدمة","راجع التفاصيل قبل المتابعة",{onNavigate("/")},onNavigate){
        if(loading) Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFFCE7F3)))
        else if(product==null) EmptyCatalog("الخدمة غير موجودة",error.ifBlank { "ربما تم حذفها أو إيقافها" })
        else product?.let { p ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(Color(0xFF65132F),Color(0xFFE83E83)))).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally){
                if(p.image!=null) AsyncImage(p.image,null,Modifier.size(150.dp).clip(RoundedCornerShape(28.dp)),contentScale=ContentScale.Crop) else T("✦",70f,900,Color.White)
                Spacer(Modifier.height(14.dp)); T("بطاقات الخدمات الرقمية",10f,800,Color.White.copy(.8f)); T(p.name,24f,900,Color.White,align=TextAlign.Center); Spacer(Modifier.height(10.dp)); T("$${"%.2f".format(p.price)} USD",30f,900,Color.White)
                p.badge?.let{T(it,10f,800,Color.White)}
            }
            Spacer(Modifier.height(14.dp)); Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){ DetailStat("التسليم",p.delivery?:"فوري",Modifier.weight(1f)); DetailStat("المدة",p.quantity?:"حسب الباقة",Modifier.weight(1f)); DetailStat("الضمان","100%",Modifier.weight(1f)) }
            if(p.description.isNotBlank()){ Spacer(Modifier.height(14.dp)); Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(16.dp)){T("تفاصيل الخدمة",14f,900,storeInk); Spacer(Modifier.height(6.dp)); T(p.description,12f,500,Th.OnSurfaceSoft)} }
            Spacer(Modifier.height(14.dp)); Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(16.dp)){
                T("بيانات التنفيذ",15f,900,storeInk); Spacer(Modifier.height(6.dp)); T("أدخل رابط الحساب أو الكود أو بيانات اللاعب حسب الخدمة",10f,500,Th.OnSurfaceMuted); Spacer(Modifier.height(12.dp))
                StoreInput(target,{target=it},"البريد الإلكتروني / رابط الحساب / ID اللاعب"); Spacer(Modifier.height(10.dp)); StoreInput(notes,{notes=it},"ملاحظات إضافية (اختياري)")
                if(error.isNotBlank()) { Spacer(Modifier.height(10.dp)); T(error,11f,700,Color(0xFFB42318)) }
                if(notice.isNotBlank()) { Spacer(Modifier.height(10.dp)); T(notice,11f,700,Color(0xFF16834A)) }
                Spacer(Modifier.height(12.dp)); T("مضمون 100% — دعم ومتابعة بعد الطلب",10f,700,Color(0xFF16834A))
            }
            Spacer(Modifier.height(14.dp));
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (target.isBlank()) { error = "أدخل رابط أو معلومات الحساب"; return@OutlinedButton }
                        scope.launch {
                            addingCart = true; error = ""; notice = ""
                            try {
                                val payload = JSONObject().put("productId", id).put("qty", 1).put("targetInfo", target.trim())
                                if (notes.trim().isNotBlank()) payload.put("notes", notes.trim()) else payload.put("notes", JSONObject.NULL)
                                Api.postJson("/api/cart", payload)
                                notice = "أضيفت الخدمة إلى سلة التسوق" 
                            } catch (e: Throwable) {
                                if ((e as? Api.ApiException)?.status == 401) onNavigate("/login")
                                else error = e.message ?: "تعذرت إضافة الخدمة إلى السلة"
                            }
                            addingCart = false
                        }
                    },
                    enabled = !addingCart && !ordering && target.isNotBlank(),
                    modifier = Modifier.weight(1f).height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = storePink)
                ) { T(if(addingCart) "جاري…" else "🛒 للسلة",12f,900,storePink) }
                Button(
                    onClick = {
                        if (target.isBlank()) { error = "يرجى إدخال رابط أو معلومات الحساب"; return@Button }
                        scope.launch {
                            ordering = true; error = ""; notice = ""
                            try {
                                val order = Api.postJson("/api/orders", JSONObject().put("productId", id).put("targetInfo", target.trim()).put("notes", notes.trim()))
                                onNavigate("/cart-success/${order.optInt("id")}")
                            } catch (e: Throwable) {
                                if ((e as? Api.ApiException)?.status == 401) onNavigate("/login")
                                else error = e.message ?: "تعذر إنشاء الطلب"
                            }
                            ordering = false
                        }
                    },
                    enabled = !ordering && !addingCart && target.isNotBlank(),
                    modifier = Modifier.weight(1.5f).height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor=storePink),
                    shape=RoundedCornerShape(18.dp)
                ) { T(if(ordering) "جارٍ إنشاء الطلب…" else "اطلب الآن • $${"%.2f".format(p.price)}",12f,900,Color.White) }
            }
            if(notice.isNotBlank()) Button(onClick={onNavigate("/cart")},modifier=Modifier.fillMaxWidth().padding(top=8.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF16834A)),shape=RoundedCornerShape(14.dp)){T("فتح السلة",12f,900,Color.White)}
            Spacer(Modifier.height(8.dp)); T("سيتم خصم قيمة الطلب من رصيد محفظتك عند التأكيد",10f,600,Th.OnSurfaceMuted,Modifier.fillMaxWidth(),align=TextAlign.Center)
        }
    }
}
@Composable private fun DetailStat(label:String,value:String,modifier:Modifier=Modifier){Column(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp,Color(0xFFF9D4E5),RoundedCornerShape(16.dp)).padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){T(label,9f,600,Th.OnSurfaceMuted);T(value,11f,900,storeInk)} }
@Composable private fun StoreInput(value:String,onChange:(String)->Unit,hint:String){Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF8FB)).border(1.dp,Color(0xFFF4BBD4),RoundedCornerShape(14.dp)).padding(12.dp)){BasicTextField(value,onChange,Modifier.fillMaxWidth(),textStyle=androidx.compose.ui.text.TextStyle(color=storeInk,fontSize=12.sp),decorationBox={inner->Box{if(value.isEmpty())T(hint,11f,400,Th.OnSurfaceMuted);inner()}})}}

@Composable fun CartScreen(onNavigate:(String)->Unit){
    StorePageFrame("سلة التسوق","راجع خدماتك قبل إتمام الطلب",{onNavigate("/")},onNavigate){
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.size(76.dp).clip(CircleShape).background(Color(0xFFFCE7F3)),contentAlignment=Alignment.Center){Lucide("shopping-cart",34.dp,storePink)}
            Spacer(Modifier.height(12.dp)); T("سلتك جاهزة لاستقبال طلباتك",16f,900,storeInk); T("أضف الخدمات التي تريدها من صفحات الألعاب والاشتراكات",11f,500,Th.OnSurfaceMuted,Modifier.padding(top=6.dp),align=TextAlign.Center)
            Spacer(Modifier.height(16.dp)); Button(onClick={onNavigate("/categories")},colors=ButtonDefaults.buttonColors(containerColor=storePink),shape=RoundedCornerShape(16.dp)){T("تصفح الخدمات",12f,900,Color.White)}
        }
        Spacer(Modifier.height(18.dp)); T("طرق الدفع المتاحة",15f,900,storeInk); Spacer(Modifier.height(10.dp));
        listOf("Bankak","O-Cash","MyCashy","Binance Pay").forEach{ Row(Modifier.fillMaxWidth().padding(bottom=8.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(13.dp),verticalAlignment=Alignment.CenterVertically){Lucide("shield-check",18.dp,storePink);Spacer(Modifier.width(10.dp));T(it,12f,800,storeInk);Spacer(Modifier.weight(1f));T("متاح عند إتمام الطلب",9f,500,Th.OnSurfaceMuted)} }
        Spacer(Modifier.height(10.dp)); T("ملاحظة: شاشة السلة هنا واجهة تنقل بصرية؛ تنفيذ الدفع والطلب يحتاج ربط المصادقة والسلة بالـ API في مرحلة لاحقة.",10f,500,Th.OnSurfaceMuted)
    }
}
@Composable private fun EmptyCatalog(title:String,sub:String){Column(Modifier.fillMaxWidth().padding(vertical=38.dp),horizontalAlignment=Alignment.CenterHorizontally){T("📦",42f,400,Color.Unspecified);Spacer(Modifier.height(8.dp));T(title,15f,900,storeInk);T(sub,10f,500,Th.OnSurfaceMuted,Modifier.padding(top=5.dp))}}

@Composable fun GameHubLandingScreen(slug:String,onNavigate:(String)->Unit){
    val title=gameNames[slug]?:slug
    val image=CatalogData.gamesFeatured.plus(CatalogData.gamesExtra).firstOrNull{it.slug==slug}?.bgImage
    val heading=when(slug){"pubg"->"PUBG MOBILE";"free-fire"->"FREE FIRE";"cod"->"CALL OF DUTY";"clash-of-clans"->"CLASH OF CLANS";"clash-royale"->"CLASH ROYALE";"mobile-legends"->"MOBILE LEGENDS";"genshin-impact"->"GENSHIN IMPACT";"fc-mobile"->"EA FC MOBILE";else->title.uppercase()}
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF4A0824),Color(0xFF210719),Color.Black)))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(290.dp)) {
                if(image!=null) AsyncImage("file:///android_asset/$image",null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xCC35051D),Color(0xCC5A0B32),Color(0xFF4A0824)))))
                Box(Modifier.align(Alignment.TopEnd).padding(18.dp).clip(CircleShape).background(Color.White.copy(.14f)).clickable{onNavigate("/")}.padding(horizontal=13.dp,vertical=8.dp)){Row(verticalAlignment=Alignment.CenterVertically){Lucide("arrow-right",15.dp,Color.White);Spacer(Modifier.width(5.dp));T("رجوع",11f,700,Color.White)}}
                Column(Modifier.align(Alignment.BottomCenter).padding(bottom=28.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    if(image!=null) AsyncImage("file:///android_asset/$image",null,Modifier.size(82.dp).clip(RoundedCornerShape(20.dp)).border(2.dp,Color.White.copy(.4f),RoundedCornerShape(20.dp)),contentScale=ContentScale.Crop)
                    Spacer(Modifier.height(13.dp)); T(heading,26f,900,Color.White,align=TextAlign.Center,spacing=.06f); T("اختر ما تريد",12f,700,Color.White.copy(.75f))
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).offset(y=(-10).dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Color.White).clickable{onNavigate("/game/$slug")}) {
                    Box(Modifier.fillMaxWidth().aspectRatio(3f/4f)) {
                        if(image!=null) AsyncImage("file:///android_asset/$image",null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xE6000000)))))
                        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) { T(if(slug=="free-fire")"جواهر Free Fire" else "${title} — الباقات",14f,900,Color.White); T("شحن مباشر على حسابك",10f,600,Color.White.copy(.85f)) }
                        Box(Modifier.align(Alignment.TopEnd).padding(9.dp).clip(CircleShape).background(Color.White.copy(.22f)).padding(horizontal=9.dp,vertical=5.dp)){T("⚡ شحن فوري",9f,800,Color.White)}
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=10.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Column{T("★★★★★",11f,900,Color(0xFFF59E0B));T("4.9 من 5",9f,600,Color.Gray)};Lucide("chevron-left",19.dp,storePink)}
                }
                if(slug=="free-fire") Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Color.White).clickable{onNavigate("/game/free-fire")}) {
                    Box(Modifier.fillMaxWidth().aspectRatio(3f/4f)) {
                        if(image!=null) AsyncImage("file:///android_asset/$image",null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xE6000000)))))
                        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)){T("حسابات Free Fire",14f,900,Color.White);T("Premium أصلية",10f,600,Color.White.copy(.85f))}
                        Box(Modifier.align(Alignment.TopEnd).padding(9.dp).clip(CircleShape).background(Color.White.copy(.22f)).padding(horizontal=9.dp,vertical=5.dp)){T("حسابات",9f,800,Color.White)}
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=10.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Column{T("★★★★★",11f,900,Color(0xFFF59E0B));T("4.9 من 5",9f,600,Color.Gray)};Lucide("chevron-left",19.dp,storePink)}
                }
            }
            Spacer(Modifier.height(30.dp))
        }
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}
