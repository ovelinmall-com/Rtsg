package com.ovelinmall.nativeapp

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

private val Btn = cssGrad(GDir.R, Tw.pink500, Tw.rose600)
private val Soft = Tw.pink700.copy(alpha = 0.8f)

@Composable
private fun Centered(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Th.Page)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight)
                .padding(horizontal = 24.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun LogoBox(pad: Dp, icon: String, size: Dp, shadow: Boolean) {
    val m = if (shadow) Modifier.cssShadow(15f, 40f, -10f, Color(0x80BE185D), 24f)
    else Modifier.cssShadow(25f, 50f, -12f, Color.Black.copy(alpha = 0.25f), 24f)
    Box(m.background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600), RoundedCornerShape(24.dp)).padding(pad)) {
        Lucide(icon, size, Color.White)
    }
}

/** .fancy-card rounded-3xl text-center space-y-4 */
@Composable
private fun Card(pad: Int, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().supportCard().padding((pad + 2).dp),
    verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
    content = content
)

@Composable
private fun LinkText(text: String, onClick: () -> Unit) =
    T(text, 14f, 700, Th.OnSurfaceSoft, Modifier.fillMaxWidth().clickable(onClick = onClick), lh = 1.4286f, align = TextAlign.Center)

@Composable
private fun Button(text: String, pad: Int, enabled: Boolean = true, onClick: () -> Unit) {
    T(text, 16f, 700, Color.White,
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.6f)
            .pressable(0.95f) { if (enabled) onClick() }
            .background(Btn, RoundedCornerShape(16.dp)).padding(vertical = pad.dp),
        align = TextAlign.Center)
}

/** pages/not-found.tsx */
@Composable
fun NotFoundScreen(onNavigate: (String) -> Unit) = Centered {
    LogoBox(24.dp, "search-x", 48.dp, false)
    T("404", 30f, 900, Th.OnSurface, Modifier.padding(top = 24.dp), lh = 1.2f)
    T("الصفحة غير موجودة", 14f, 400, Soft, Modifier.padding(top = 8.dp), lh = 1.4286f)
    T("العودة للرئيسية", 16f, 700, Color.White,
        Modifier.padding(top = 24.dp).pressable(0.95f) { onNavigate("/") }
            .cssShadow(10f, 15f, -3f, Color.Black.copy(alpha = 0.1f), 16f)
            .background(Btn, RoundedCornerShape(16.dp)).padding(horizontal = 24.dp, vertical = 12.dp))
}

/** pages/verify-email.tsx */
@Composable
fun VerifyEmailScreen(token: String, onNavigate: (String) -> Unit) {
    var status by remember { mutableStateOf("loading") }
    var msg by remember { mutableStateOf("") }
    LaunchedEffect(token) {
        if (token.isEmpty()) { status = "error"; msg = "رمز التحقق مفقود"; return@LaunchedEffect }
        runCatching { Api.post("/api/auth/verify-email", JSONObject().put("token", token)) }
            .onSuccess { (ok, e) ->
                if (ok) status = "success"
                else { status = "error"; msg = if (e == "حدث خطأ") "رمز غير صالح أو منتهي" else e }
            }
            .onFailure { status = "error"; msg = "تعذر الاتصال بالخادم" }
    }
    Centered {
        LogoBox(16.dp, "sparkles", 32.dp, true)
        Spacer(Modifier.height(32.dp))
        Card(32) {
            when (status) {
                "loading" -> {
                    val spin = rememberInfiniteTransition(label = "spin")
                    val a by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "a")
                    Lucide("loader-circle", 48.dp, Tw.pink400, Modifier.rotate(a))
                    T("جارٍ التحقق...", 16f, 600, Th.OnSurfaceSoft)
                }
                "success" -> {
                    Lucide("check-circle-2", 56.dp, Tw.green500)
                    T("تم التحقق!", 24f, 900, Th.OnSurface, lh = 1.3333f)
                    T("تم تأكيد بريدك الإلكتروني بنجاح", 14f, 400, Soft, align = TextAlign.Center)
                    Button("الذهاب لحسابي", 12) { onNavigate("/account") }
                }
                else -> {
                    Lucide("x-circle", 56.dp, Tw.red400)
                    T("فشل التحقق", 20f, 900, Th.OnSurface, lh = 1.4f)
                    T(msg, 14f, 400, Soft, align = TextAlign.Center)
                    LinkText("العودة لحسابي لإعادة الإرسال") { onNavigate("/account") }
                }
            }
        }
    }
}

@Composable
private fun PasswordField(label: String, value: String, onChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(bottom = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Lucide("lock", 14.dp, Th.OnSurface)
            T(label, 12f, 600, Th.OnSurface, lh = 1.3333f)
        }
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            textStyle = tstyle(14f, 400, Color(0xFF361726), 1.4286f, TextAlign.Start, 0f, false, null, null),
            singleLine = true, cursorBrush = SolidColor(Tw.pink600),
            visualTransformation = PasswordVisualTransformation(),
            decorationBox = { field ->
                Box(
                    Modifier.background(Th.Surface, shape)
                        .border(if (focused) 2.dp else 1.dp, if (focused) Tw.pink400 else Th.SurfaceLine, shape)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (value.isEmpty()) T("••••••", 14f, 400, Th.OnSurfaceMuted, lh = 1.4286f)
                    field()
                }
            }
        )
    }
}

/** pages/reset-password.tsx */
@Composable
fun ResetPasswordScreen(token: String, onNavigate: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (done) LaunchedEffect(Unit) { delay(3000); onNavigate("/login") }
    Centered {
        LogoBox(16.dp, "sparkles", 32.dp, true)
        T("كلمة مرور جديدة", 30f, 900, Color.White, Modifier.padding(top = 16.dp), lh = 1.2f)
        T("أدخل كلمة المرور الجديدة لحسابك", 14f, 400, Th.OnSurfaceSoft, Modifier.padding(top = 4.dp, bottom = 32.dp))
        when {
            token.isEmpty() -> Card(32) {
                Lucide("x-circle", 56.dp, Tw.red400)
                T("رابط غير صالح", 20f, 900, Th.OnSurface, lh = 1.4f)
                T("هذا الرابط غير صالح أو منتهي الصلاحية", 14f, 400, Soft, align = TextAlign.Center)
                LinkText("طلب رابط جديد") { onNavigate("/forgot-password") }
            }
            done -> Card(32) {
                Lucide("check-circle-2", 56.dp, Tw.green500)
                T("تم بنجاح!", 20f, 900, Th.OnSurface, lh = 1.4f)
                T("تم تغيير كلمة مرورك بنجاح", 14f, 400, Soft)
                T("جارٍ تحويلك لصفحة الدخول...", 12f, 400, Tw.pink500)
            }
            else -> Card(24) {
                PasswordField("كلمة المرور الجديدة", password) { password = it }
                PasswordField("تأكيد كلمة المرور", confirm) { confirm = it }
                error?.let {
                    Row(Modifier.fillMaxWidth().background(Th.SurfaceHigh, RoundedCornerShape(12.dp)).padding(12.dp),
                        Arrangement.spacedBy(8.dp)) {
                        Lucide("alert-circle", 16.dp, Tw.red600, Modifier.padding(top = 2.dp))
                        T(it, 12f, 400, Tw.red600, lh = 1.3333f)
                    }
                }
                Button(if (loading) "جارٍ الحفظ..." else "حفظ كلمة المرور الجديدة", 14, !loading) {
                    error = null
                    when {
                        password.length < 4 -> error = "كلمة المرور قصيرة جداً (4 أحرف على الأقل)"
                        password != confirm -> error = "كلمتا المرور غير متطابقتَين"
                        else -> {
                            loading = true
                            scope.launch {
                                runCatching { Api.post("/api/auth/reset-password", JSONObject().put("token", token).put("password", password)) }
                                    .onSuccess { (ok, e) -> if (ok) done = true else error = e }
                                    .onFailure { error = "تعذر الاتصال بالخادم" }
                                loading = false
                            }
                        }
                    }
                }
            }
        }
    }
}
