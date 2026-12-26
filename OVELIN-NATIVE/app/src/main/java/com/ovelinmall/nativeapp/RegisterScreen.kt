package com.ovelinmall.nativeapp

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/**
 * pages/register.tsx + components/RegistrationForm.tsx — الواجهة فقط.
 * REGISTRATION_REFERRAL_ENABLED = false في الموقع: كود الإحالة ورقم الهاتف وشاشة SMS ما بتظهر.
 */
@Composable
fun RegisterScreen(
    onNavigate: (String) -> Unit,
    busy: Boolean = false,
    serverError: String? = null,
    onCreate: (username: String, email: String, password: String) -> Unit = { _, _, _ -> }
) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    fun submit() {
        // same checks the browser does first (required / minLength / type=email)
        fun tooShort(n: Int) = "يُرجى استخدام $n أحرف على الأقل"
        val required = "يُرجى ملء هذا الحقل"
        val native = when {
            username.isEmpty() -> required
            username.length < 3 -> tooShort(3)
            password.isEmpty() -> required
            password.length < 4 -> tooShort(4)
            confirm.isEmpty() -> required
            confirm.length < 4 -> tooShort(4)
            email.isEmpty() -> required
            !Regex("^[^\\s@]+@[^\\s@]+$").matches(email.trim()) -> "يُرجى إدخال عنوان بريد إلكتروني صحيح"
            else -> null
        }
        if (native != null) {
            Toast.makeText(context, native, Toast.LENGTH_SHORT).show()
            return
        }
        formError = null
        if (password != confirm) { formError = "كلمتا المرور غير متطابقتين"; return }
        if (!Regex("^[^\\s@]+@gmail\\.com$", RegexOption.IGNORE_CASE).matches(email.trim())) {
            formError = "يُقبَل البريد الإلكتروني من Gmail فقط (@gmail.com)"
            return
        }
        onCreate(username.trim(), email.trim(), password)
    }

    // motion: header slides down 12, form slides up 16, both fade in
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(300)) }

    Box(Modifier.fillMaxSize().background(Th.Page)) {
        BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight)
                    .padding(horizontal = 24.dp, vertical = 40.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    Modifier.padding(bottom = 32.dp).graphicsLayer {
                        alpha = enter.value
                        translationY = -12.dp.toPx() * (1f - enter.value)
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.cssShadow(15f, 40f, -10f, Color(0x80BE185D), 24f)) {
                        AsyncImage(
                            "file:///android_asset/icon-192.png", "Ovelin",
                            Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)), contentScale = ContentScale.Crop
                        )
                    }
                    T("أنشئ حسابك", 30f, 900, Th.OnSurface, Modifier.padding(top = 16.dp), lh = 1.2f, align = TextAlign.Center)
                    T("أدخل بياناتك لإنشاء حساب جديد", 14f, 400, Th.OnSurfaceSoft.copy(alpha = 0.8f), Modifier.padding(top = 4.dp), lh = 1.4286f, align = TextAlign.Center)
                }

                Column(
                    Modifier.widthIn(max = 448.dp).fillMaxWidth().graphicsLayer {
                        alpha = enter.value
                        translationY = 16.dp.toPx() * (1f - enter.value)
                    }.supportCard().padding(26.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column {
                        RegLabel("user", "اسم المستخدم")
                        RegInput(username, { username = it.take(50) }, "ovelin_user")
                    }
                    Column {
                        RegLabel("lock", "كلمة المرور")
                        PasswordInput(password, { password = it }, showPassword, "كلمة المرور") { showPassword = !showPassword }
                    }
                    Column {
                        RegLabel("lock", "تأكيد كلمة المرور")
                        val match = if (confirm.isEmpty()) null else confirm == password
                        PasswordInput(
                            confirm, { confirm = it }, showConfirm, "تأكيد كلمة المرور",
                            border = when (match) { false -> Tw.red400; true -> Tw.green400; null -> Tw.pink200 },
                            bg = when (match) { false -> Tw.red50; true -> Tw.green50; null -> Tw.pink50.copy(alpha = 0.4f) }
                        ) { showConfirm = !showConfirm }
                        if (match == false) T("كلمتا المرور غير متطابقتين", 11f, 400, Tw.red500, Modifier.padding(top = 4.dp))
                    }
                    Column {
                        RegLabel("mail", "البريد الإلكتروني")
                        RegInput(email, { email = it }, "you@gmail.com", ltr = true, keyboard = KeyboardType.Email)
                        if (email.isNotEmpty()) {
                            val s = RoundedCornerShape(20.dp)
                            Row(
                                Modifier.padding(top = 8.dp).fillMaxWidth().background(Th.SurfaceHigh, s).border(1.dp, Th.SurfaceLine, s)
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Lucide("info", 14.dp, Tw.pink500, Modifier.padding(top = 2.dp))
                                T(
                                    "نحن نحاول جعل التسجيل سريعًا وسهلًا؛ لذا نرجو التأكد من أن هذا البريد الإلكتروني ملكك، فهو الوسيلة الوحيدة لاستعادة كلمة المرور عند نسيانها.",
                                    11f, 400, Tw.pink800, Modifier.weight(1f), lh = 1.625f
                                )
                            }
                        } else {
                            TA(
                                buildAnnotatedString {
                                    append("يُقبَل Gmail فقط (")
                                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append("@gmail.com") }
                                    append(")")
                                },
                                11f, 400, Tw.pink500, Modifier.fillMaxWidth().padding(top = 4.dp)
                            )
                        }
                    }

                    (formError ?: serverError)?.let {
                        Row(
                            Modifier.fillMaxWidth().background(Th.SurfaceHigh, RoundedCornerShape(20.dp)).padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Lucide("alert-circle", 16.dp, Tw.red600, Modifier.padding(top = 2.dp))
                            T(it, 12f, 400, Tw.red600, Modifier.weight(1f), lh = 1.3333f)
                        }
                    }

                    val s = RoundedCornerShape(16.dp)
                    Row(
                        Modifier.fillMaxWidth().pressable(0.95f) { if (!busy) submit() }
                            .alpha(if (busy) 0.6f else 1f)
                            .cssShadow(10f, 15f, -3f, Color.Black.copy(alpha = 0.1f), 16f)
                            .background(cssGrad(GDir.R, Tw.pink500, Tw.rose600), s)
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (busy) {
                            val inf = rememberInfiniteTransition(label = "busy")
                            val a by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "a")
                            Lucide("loader-circle", 16.dp, Color.White, Modifier.rotate(a))
                        }
                        T(if (busy) "جارٍ إنشاء الحساب..." else "إنشاء حساب", 16f, 700, Color.White)
                    }

                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
                        T("لديك حساب بالفعل؟ ", 12f, 400, Color(0xFF8A5C73), lh = 1.3333f)
                        T("تسجيل الدخول", 12f, 700, Th.OnSurfaceSoft, Modifier.clickable { onNavigate("/login") }, lh = 1.3333f)
                    }
                    T(
                        "العودة للرئيسية", 11f, 400, Tw.pink700.copy(alpha = 0.8f),
                        Modifier.fillMaxWidth().clickable { onNavigate("/") }, align = TextAlign.Center
                    )
                }
            }
        }
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun RegLabel(icon: String, text: String) {
    Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Lucide(icon, 14.dp, Th.OnSurface)
        T(text, 12f, 600, Th.OnSurface, lh = 1.3333f)
        T("*", 12f, 700, Tw.red500, lh = 1.3333f)
    }
}

@Composable
private fun RegInput(
    value: String, onChange: (String) -> Unit, placeholder: String,
    border: Color = Tw.pink200, bg: Color = Tw.pink50.copy(alpha = 0.4f),
    padStart: Int = 16, secret: Boolean = false, ltr: Boolean = false, keyboard: KeyboardType = KeyboardType.Text
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val dir = if (ltr) TextDirection.Ltr else TextDirection.Content
    // text-left for the LTR e-mail field = TextAlign.Left
    val align = if (ltr) TextAlign.Left else TextAlign.Start
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        textStyle = tstyle(14f, 400, Color(0xFF361726), 1.4286f, align, 0f, false, null, null).copy(textDirection = dir),
        singleLine = true, cursorBrush = SolidColor(Tw.pink600),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, autoCorrectEnabled = false),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        decorationBox = { field ->
            Box(
                Modifier.then(if (focused) Modifier.focusRing() else Modifier)
                    .background(bg, shape).border(1.dp, border, shape)
                    .padding(start = (padStart + 1).dp, end = 17.dp, top = 13.dp, bottom = 13.dp)
            ) {
                if (value.isEmpty()) T(placeholder, 14f, 400, Th.OnSurfaceMuted, Modifier.fillMaxWidth(), lh = 1.4286f, align = align)
                field()
            }
        }
    )
}

/** focus:ring-2 ring-pink-400 (drawn outside the box) */
private fun Modifier.focusRing(): Modifier = drawBehind {
    val w = 2.dp.toPx()
    val r = 16.dp.toPx() + w / 2f
    drawRoundRect(Tw.pink400, Offset(-w / 2f, -w / 2f), Size(size.width + w, size.height + w), CornerRadius(r, r), Stroke(w))
}

@Composable
private fun PasswordInput(
    value: String, onChange: (String) -> Unit, show: Boolean, what: String,
    border: Color = Tw.pink200, bg: Color = Tw.pink50.copy(alpha = 0.4f), onToggle: () -> Unit
) {
    Box {
        RegInput(value, onChange, "••••••", border, bg, padStart = 44, secret = !show, keyboard = KeyboardType.Password)
        // absolute left-3 (left = end in RTL)
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).clickable(onClickLabel = (if (show) "إخفاء " else "إظهار ") + what, onClick = onToggle)) {
            Lucide(if (show) "eye-off" else "eye", 16.dp, Tw.pink400)
        }
    }
}
