package com.ovelinmall.nativeapp

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

private val AuthPink = Color(0xFFEC4899)
private val AuthRose = Color(0xFFBE185D)
private val AuthInk = Color(0xFF831843)
private val AuthMuted = Color(0xFF9D5478)
private val AuthBorder = Color(0xFFF3C5D9)
private val AuthBg = Color(0xFFFFFBFE)

@Composable
private fun AuthFrame(title: String, subtitle: String, navigate: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val context = LocalContext.current
    val bitmap = remember { runCatching { context.assets.open("icon-192.png").use { BitmapFactory.decodeStream(it) } }.getOrNull() }
    Column(Modifier.fillMaxSize().background(AuthBg).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (bitmap != null) Image(bitmap.asImageBitmap(), null, Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)))
        else Box(Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)).background(AuthPink), contentAlignment = Alignment.Center) { T("O", 38f, 900, Color.White) }
        Spacer(Modifier.height(16.dp))
        T(title, 28f, 900, AuthInk)
        Spacer(Modifier.height(5.dp))
        T(subtitle, 13f, 500, AuthMuted)
        Spacer(Modifier.height(28.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White).border(1.5.dp, Color(0x8CC8C8C8), RoundedCornerShape(26.dp)).padding(20.dp), content = content)
        Spacer(Modifier.height(16.dp))
        T("OVELIN MALL", 11f, 800, AuthMuted)
    }
}

@Composable
private fun AuthField(label: String, value: String, onValue: (String) -> Unit, placeholder: String, password: Boolean = false, email: Boolean = false) {
    Column(Modifier.fillMaxWidth()) {
        T(label, 12f, 700, AuthInk)
        Spacer(Modifier.height(7.dp))
        BasicTextField(value, onValue, Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color(0xD9FFFFFF)).border(1.dp, AuthBorder, RoundedCornerShape(15.dp)).padding(horizontal = 15.dp, vertical = 14.dp), singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = AuthInk, fontSize = 14.sp), keyboardOptions = KeyboardOptions(keyboardType = if (email) KeyboardType.Email else KeyboardType.Text), visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None, decorationBox = { inner -> Box { if (value.isEmpty()) T(placeholder, 13f, 400, Color(0xFFB88A9F)); inner() } })
    }
}

@Composable
private fun AuthButton(label: String, loading: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(AuthPink, AuthRose))).clickable(enabled = !loading, onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (loading) CircularProgressIndicator(Modifier.size(19.dp), color = Color.White, strokeWidth = 2.dp) else T(label, 14f, 800, Color.White)
    }
}

@Composable
private fun AuthError(message: String?) { if (!message.isNullOrBlank()) { Spacer(Modifier.height(12.dp)); Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF0F1)).padding(12.dp)) { T(message, 12f, 600, Color(0xFFB42335)) } } }

@Composable
fun LoginScreen(navigate: (String) -> Unit) {
    var identifier by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; var error by remember { mutableStateOf<String?>(null) }; var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AuthFrame("أهلاً بعودتك", "سجّل دخولك للمتابعة في OVELIN MALL", navigate) {
        AuthField("اسم المستخدم أو البريد الإلكتروني", identifier, { identifier = it }, "ovelin_user أو you@example.com")
        Spacer(Modifier.height(7.dp)); T("تأكد أن البريد الإلكتروني يبدأ بحرف صغير — مثال: a@gmail.com وليس A@gmail.com", 10.5f, 700, Color(0xFFD18A24))
        Spacer(Modifier.height(16.dp)); AuthField("كلمة المرور", password, { password = it }, "••••••", password = true)
        AuthError(error); Spacer(Modifier.height(18.dp))
        AuthButton(if (loading) "جارٍ الدخول..." else "تسجيل الدخول", loading) {
            error = null
            if (identifier.trim().length < 3 || password.isEmpty()) { error = "اسم المستخدم وكلمة المرور مطلوبان"; return@AuthButton }
            loading = true
            scope.launch { try { Api.postJson("/api/auth/login", JSONObject().put("identifier", identifier.trim()).put("password", password)); navigate("/account") } catch (e: Exception) { error = e.message ?: "بيانات الدخول غير صحيحة"; } finally { loading = false } }
        }
        Spacer(Modifier.height(17.dp)); T("نسيت كلمة المرور؟", 12f, 700, AuthRose, Modifier.fillMaxWidth().clickable { navigate("/forgot-password") }, align = TextAlign.Center)
        Spacer(Modifier.height(13.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { T("ليس لديك حساب؟ ", 12f, 500, AuthMuted); T("أنشئ حساب جديد", 12f, 800, AuthRose, Modifier.clickable { navigate("/register") }) }
        Spacer(Modifier.height(13.dp)); T("العودة للرئيسية", 11f, 600, AuthMuted, Modifier.fillMaxWidth().clickable { navigate("/") }, align = TextAlign.Center)
    }
}

@Composable
fun ForgotPasswordScreen(navigate: (String) -> Unit) {
    var email by remember { mutableStateOf("") }; var error by remember { mutableStateOf<String?>(null) }; var sent by remember { mutableStateOf(false) }; var loading by remember { mutableStateOf(false) }; val scope = rememberCoroutineScope()
    AuthFrame("نسيت كلمة المرور؟", "أدخل بريدك وسنرسل لك رابط إعادة التعيين", navigate) {
        if (sent) {
            T("✓", 42f, 900, Color(0xFF22A06B), Modifier.fillMaxWidth(), align = TextAlign.Center); Spacer(Modifier.height(12.dp)); T("تم الإرسال!", 20f, 900, AuthInk, Modifier.fillMaxWidth(), align = TextAlign.Center); Spacer(Modifier.height(10.dp)); T("إذا كان هذا البريد مسجّلاً لدينا، فستصلك رسالة برابط إعادة تعيين كلمة المرور", 13f, 500, AuthMuted, Modifier.fillMaxWidth(), align = TextAlign.Center); Spacer(Modifier.height(10.dp)); T("في حال لم يصلك البريد، يُرجى التوجه إلى مجلد الرسائل غير المرغوب فيها (Spam).", 11f, 600, AuthMuted); Spacer(Modifier.height(8.dp)); T("الرابط صالح لمدة 30 دقيقة", 11f, 500, AuthMuted)
        } else {
            AuthField("البريد الإلكتروني", email, { email = it }, "you@gmail.com", email = true); AuthError(error); Spacer(Modifier.height(18.dp))
            AuthButton(if (loading) "جارٍ الإرسال..." else "تأكيد", loading) { error = null; if (email.isBlank()) { error = "أدخل بريدك الإلكتروني"; return@AuthButton }; loading = true; scope.launch { try { Api.postJson("/api/auth/forgot-password", JSONObject().put("identifier", email.trim())); sent = true } catch (e: Exception) { error = e.message ?: "تعذر الاتصال بالخادم" } finally { loading = false } } }
        }
        Spacer(Modifier.height(18.dp)); T("تذكّرت كلمة المرور؟ تسجيل الدخول", 12f, 700, AuthRose, Modifier.fillMaxWidth().clickable { navigate("/login") }, align = TextAlign.Center)
    }
}

@Composable
fun ResetPasswordScreen(token: String, navigate: (String) -> Unit) {
    var password by remember { mutableStateOf("") }; var confirm by remember { mutableStateOf("") }; var error by remember { mutableStateOf<String?>(null) }; var done by remember { mutableStateOf(false) }; var loading by remember { mutableStateOf(false) }; val scope = rememberCoroutineScope()
    AuthFrame("كلمة مرور جديدة", "أدخل كلمة المرور الجديدة لحسابك", navigate) {
        if (token.isBlank()) { T("رابط غير صالح", 20f, 900, AuthInk); T("هذا الرابط غير صالح أو منتهي الصلاحية", 13f, 500, AuthMuted); T("طلب رابط جديد", 12f, 800, AuthRose, Modifier.clickable { navigate("/forgot-password") }) }
        else if (done) { T("تم بنجاح!", 20f, 900, Color(0xFF168B58)); T("تم تغيير كلمة مرورك بنجاح", 13f, 500, AuthMuted); T("العودة لتسجيل الدخول", 12f, 800, AuthRose, Modifier.clickable { navigate("/login") }) }
        else {
            AuthField("كلمة المرور الجديدة", password, { password = it }, "••••••", password = true); Spacer(Modifier.height(15.dp)); AuthField("تأكيد كلمة المرور", confirm, { confirm = it }, "••••••", password = true); AuthError(error); Spacer(Modifier.height(18.dp))
            AuthButton(if (loading) "جارٍ الحفظ..." else "حفظ كلمة المرور الجديدة", loading) { error = when { password.length < 4 -> "كلمة المرور قصيرة جداً (4 أحرف على الأقل)"; password != confirm -> "كلمتا المرور غير متطابقتَين"; else -> null }; if (error == null) { loading = true; scope.launch { try { Api.postJson("/api/auth/reset-password", JSONObject().put("token", token).put("password", password)); done = true } catch (e: Exception) { error = e.message ?: "حدث خطأ" } finally { loading = false } } } }
        }
    }
}

@Composable
fun RegisterScreen(navigate: (String) -> Unit) {
    var username by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; var confirm by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }; var error by remember { mutableStateOf<String?>(null) }; var loading by remember { mutableStateOf(false) }; val scope = rememberCoroutineScope()
    AuthFrame("أنشئ حسابك", "أدخل بياناتك لإنشاء حساب جديد", navigate) {
        AuthField("اسم المستخدم *", username, { username = it }, "ovelin_user")
        Spacer(Modifier.height(14.dp)); AuthField("كلمة المرور *", password, { password = it }, "••••••", password = true)
        Spacer(Modifier.height(14.dp)); AuthField("تأكيد كلمة المرور *", confirm, { confirm = it }, "••••••", password = true)
        if (confirm.isNotEmpty() && confirm != password) { Spacer(Modifier.height(5.dp)); T("كلمتا المرور غير متطابقتين", 11f, 600, Color(0xFFDC3545)) }
        Spacer(Modifier.height(14.dp)); AuthField("البريد الإلكتروني *", email, { email = it }, "you@gmail.com", email = true)
        Spacer(Modifier.height(7.dp)); T("يُقبَل Gmail فقط (@gmail.com)", 11f, 500, AuthMuted)
        AuthError(error); Spacer(Modifier.height(18.dp))
        AuthButton(if (loading) "جارٍ إنشاء الحساب..." else "إنشاء حساب", loading) {
            error = when { username.trim().length !in 3..50 -> "اسم المستخدم يجب أن يكون بين 3 و 50 حرفاً"; password.length < 4 -> "كلمة السر قصيرة جداً (4 أحرف على الأقل)"; password != confirm -> "كلمتا المرور غير متطابقتين"; !email.trim().matches(Regex("^[^\\s@]+@gmail\\.com$", RegexOption.IGNORE_CASE)) -> "يُقبَل البريد الإلكتروني من Gmail فقط (@gmail.com)"; else -> null }
            if (error == null) { loading = true; scope.launch { try { Api.postJson("/api/auth/register", JSONObject().put("username", username.trim()).put("email", email.trim()).put("password", password)); navigate("/account") } catch (e: Exception) { error = e.message ?: "تعذر إنشاء الحساب" } finally { loading = false } } }
        }
        Spacer(Modifier.height(17.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { T("لديك حساب بالفعل؟ ", 12f, 500, AuthMuted); T("تسجيل الدخول", 12f, 800, AuthRose, Modifier.clickable { navigate("/login") }) }
        Spacer(Modifier.height(13.dp)); T("العودة للرئيسية", 11f, 600, AuthMuted, Modifier.fillMaxWidth().clickable { navigate("/") }, align = TextAlign.Center)
    }
}
