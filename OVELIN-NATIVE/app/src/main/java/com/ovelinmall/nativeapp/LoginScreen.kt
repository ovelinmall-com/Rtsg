package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

private val Pink900 = Color(0xFF831843)
private val Pink800 = Color(0xFF9D174D)
private val Pink700 = Color(0xFFBE185D)
private val Pink600 = Color(0xFFDB2777)
private val Pink400 = Color(0xFFF472B6)
private val Pink200 = Color(0xFFFBCFE8)

/** pages/login.tsx — الواجهة فقط */
@Composable
fun LoginScreen(onNavigate: (String) -> Unit) {
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val activity = androidx.compose.ui.platform.LocalContext.current
    val submit: () -> Unit = {
        if (!busy) {
            if (identifier.isBlank() || password.isEmpty()) error = "اسم المستخدم وكلمة السر مطلوبان"
            else {
                busy = true; error = null
                scope.launch {
                    error = Session.login(identifier.trim(), password)
                    busy = false
                    if (error == null) onNavigate("/account")
                }
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Color.White)) {
        BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight)
                    .padding(horizontal = 24.dp, vertical = 40.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.cssShadow(15f, 40f, -10f, Color(0x80BE185D), 24f)) {
                    AsyncImage("file:///android_asset/icon-192.png", "Ovelin",
                        Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)), contentScale = ContentScale.Crop)
                }
                T("أهلاً بعودتك", 30f, 900, Pink900, Modifier.padding(top = 16.dp), lh = 1.2f)
                T("سجّل دخولك للمتابعة في OVELIN MALL", 14f, 400, Pink700.copy(alpha = 0.8f), Modifier.padding(top = 4.dp, bottom = 32.dp))

                val card = RoundedCornerShape(24.dp)
                Column(
                    Modifier.fillMaxWidth().cssShadow(20f, 40f, -8f, Color.Black.copy(alpha = 0.06f), 24f)
                        .background(Color.White, card).border(2.dp, Color(0x8CC8C8C8), card).padding(26.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column {
                        Label("user", "اسم المستخدم أو البريد الإلكتروني")
                        Input(identifier, { identifier = it }, "ovelin_user أو you@example.com")
                        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Lucide("alert-circle", 12.dp, Color(0xFFD97706), Modifier.padding(top = 2.dp))
                            TA(buildAnnotatedString {
                                val bold = SpanStyle(fontWeight = FontWeight.Black)
                                append("تأكد أن البريد الإلكتروني يبدأ بحرف صغير — مثال: ")
                                withStyle(bold) { append("\u2066a@gmail.com\u2069") }
                                append(" وليس ")
                                withStyle(bold) { append("\u2066A@gmail.com\u2069") }
                            }, 10.5f, 600, Color(0xFFD97706))
                        }
                    }
                    Column {
                        Label("lock", "كلمة المرور")
                        Input(password, { password = it }, "••••••", secret = true)
                    }
                    Box(
                        Modifier.fillMaxWidth().pressable(0.95f, submit)
                            .cssShadow(10f, 15f, -3f, Color.Black.copy(alpha = 0.1f), 16f)
                            .background(cssGrad(GDir.R, Color(0xFFEC4899), Color(0xFFE11D48)), RoundedCornerShape(16.dp))
                            .padding(vertical = 14.dp), contentAlignment = Alignment.Center
                    ) { T(if (busy) "…" else "تسجيل الدخول", 16f, 700, Color.White) }
                    error?.let { T(it, 12f, 600, Color(0xFFDC2626), Modifier.fillMaxWidth(), align = TextAlign.Center) }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val line = cssGrad(GDir.R, Color.Transparent, Pink200, Color.Transparent)
                        Box(Modifier.weight(1f).height(1.dp).background(line))
                        T("أو", 12f, 700, Pink400, Modifier.padding(horizontal = 4.dp))
                        Box(Modifier.weight(1f).height(1.dp).background(line))
                    }
                    val g = RoundedCornerShape(16.dp)
                    Row(
                        Modifier.fillMaxWidth().pressable(0.97f) {
                            if (!busy) {
                                busy = true; error = null
                                scope.launch {
                                    error = googleLogin(activity)
                                    busy = false
                                    if (error == null && Session.user != null) onNavigate("/account")
                                }
                            }
                        }
                            .cssShadow(2f, 16f, -4f, Color(0x2E4285F4), 16f)
                            .background(Color.White, g).border(1.dp, Color(0xFFE5E7EB), g)
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(20.dp)) { for ((d, c) in GOOGLE) BrandIcon(d, 20.dp, c) }
                        T("المتابعة بواسطة Google", 14f, 700, Color(0xFF374151))
                    }
                    Link("نسيت كلمة المرور؟", 12f, 600, Pink600) { onNavigate("/forgot-password") }
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
                        T("ليس لديك حساب؟ ", 12f, 400, Color(0xFF8A5C73))
                        T("أنشئ حساب جديد", 12f, 700, Pink600, Modifier.clickable { onNavigate("/register") })
                    }
                    Box(Modifier.fillMaxWidth().border(1.dp, Pink200, RoundedCornerShape(16.dp)).clickable { Session.enterDemo(); onNavigate("/account") }.padding(12.dp), contentAlignment = Alignment.Center) {
                        T("🧪 تجربة بدون سيرفر", 13f, 700, Pink700)
                    }
                    Link("العودة للرئيسية", 11f, 400, Pink700.copy(alpha = 0.8f)) { onNavigate("/") }
                }
            }
        }
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun Link(text: String, size: Float, weight: Int, color: Color, onClick: () -> Unit) {
    T(text, size, weight, color, Modifier.fillMaxWidth().clickable(onClick = onClick), align = TextAlign.Center)
}

@Composable
private fun Label(icon: String, text: String) {
    Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Lucide(icon, 14.dp, Pink800)
        T(text, 12f, 600, Pink800)
    }
}

@Composable
private fun Input(value: String, onChange: (String) -> Unit, placeholder: String, secret: Boolean = false) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val style = tstyle(14f, 400, Color(0xFF361726), 1.43f, TextAlign.Start, 0f, false, null, null)
        .copy(textDirection = TextDirection.Content)
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        textStyle = style, singleLine = true, cursorBrush = SolidColor(Pink600),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        decorationBox = { field ->
            Box(
                Modifier.background(Color.White, shape)
                    .border(if (focused) 2.dp else 1.dp, if (focused) Pink400 else Pink200, shape)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (value.isEmpty()) T(placeholder, 14f, 400, Color(0xFF9CA3AF), lh = 1.43f)
                field()
            }
        }
    )
}

private val GOOGLE = listOf(
    "M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" to Color(0xFF4285F4),
    "M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" to Color(0xFF34A853),
    "M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" to Color(0xFFFBBC05),
    "M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" to Color(0xFFEA4335)
)
