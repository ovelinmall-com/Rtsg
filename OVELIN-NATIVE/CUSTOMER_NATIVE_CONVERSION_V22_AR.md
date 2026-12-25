# OVELIN MALL — تحويل واجهات العميل إلى Compose (v22)

## نتيجة حصر المسارات

تم الرجوع إلى `artifacts/ovelin/src/App.tsx` في أرشيف المصدر الأصلي، وإعادة استخراج المسارات بدلاً من الاعتماد على أرقام التقارير السابقة. المصدر يحتوي على **66 مساراً**، منها **52 مساراً للعميل**. تمت مراجعة التوجيه في `MainActivity.kt`: كل مسارات العميل الـ52 تذهب الآن إلى تنفيذ Kotlin/Jetpack Compose، ولا يوجد مسار عميل يذهب إلى React/WebView fallback.

**التغطية الحالية من ناحية المسارات: 52/52 Compose dispatch.** هذا لا يعني أن المطابقة البصرية Pixel-by-pixel قد اكتملت أو أن كل عمليات الخادم اختُبرت.

## ما أُنجز في دفعة v22

- إضافة `NativeCartScreen` وربطه في `MainActivity.kt` بدلاً من السلة الشكلية السابقة. تستخدم الشاشة نفس مسارات الموقع: `GET /api/cart` و`DELETE /api/cart/:id` و`POST /api/cart/checkout`.
- ربط زر إضافة للسلة في تفاصيل المنتج بـ`POST /api/cart`، وربط زر الطلب المباشر بـ`POST /api/orders` الموجود في Backend.
- استكمال تعديل مفاتيح Developer API: تعديل اسم المفتاح والخدمات المسموحة عبر `PATCH /api/account/developer-api/keys/:keyId`.
- تعديل صفحات الجوائز والعجلة والعروض وصالة الفخامة حتى تُظهر خطأ تكامل واضحاً عند غياب واجهات الخادم بدلاً من ادعاء أن الخدمة فارغة أو عرض بيانات تجريبية.
- رفع إصدار التطبيق إلى `versionCode 22` و`versionName 0.22.0`.

## فجوات Backend التي ظهرت بالمقارنة

هذه ليست واجهات ناقصة من جهة Compose؛ هي مسارات API يستدعيها الموقع أو تحتاجها واجهات العميل، ولم أجد تعريفها في ملفات Backend المرفقة. لم أُنشئ endpoints من عندي ولم أضع بيانات وهمية:

| الوظيفة | المسارات غير الموجودة في Backend المرفق |
|---|---|
| السلة | `/api/cart`, `/api/cart/:id`, `/api/cart/checkout` |
| السحوبات | `/api/prize-draws`, `/api/prize-draws/my-tickets` |
| عجلة الحظ | `/api/spin/prizes`, `/api/spin/status`, `/api/spin` |
| العروض العامة | `/api/flash-sales/active` |
| صالة الفخامة والولاء | `/api/loyalty`, `/api/achievements`, `/api/prime/*`, `/api/monthly-goal`, `/api/leaderboard`, `/api/travel/destinations` |
| واجهة Crypto القديمة | `/api/crypto/*` |

ملاحظة: تفاصيل المنتج توفر أيضاً طلباً مباشراً على `/api/orders`، وهذا المسار موجود في Backend؛ لذلك لا يتوقف الطلب المباشر على واجهة السلة. أما السلة فتنفّذ عقود React نفسها، لكنها ستعرض خطأ الخادم إن لم تكن endpoints موجودة في الخادم المنشور أيضاً.

صفحة Crypto Native تستخدم مسارات الإيداع الفعلية الموجودة ضمن نظام المحفظة وNOWPayments بدلاً من مسارات `/api/crypto/*` غير الموجودة في المصدر الخلفي.

## ما لم يُنجز / حدود التحقق

- تحويل واجهات العميل إلى Compose على مستوى التوجيه تم: 52/52.
- لم أتحقق بصرياً من كل شاشة بمقارنة screenshot مقابل المصدر؛ لا أصف المطابقة بأنها Pixel-perfect حتى تتم هذه المراجعة.
- الوظائف التي يعتمد تنفيذها على endpoints غير الموجودة في حزمة Backend أعلاه تظل غير قابلة للتأكيد حتى تُستكمل على الخادم أو يُقدَّم مصدرها الصحيح.
- لم يتم بناء APK: لا يوجد Gradle executable أو Gradle Wrapper في المشروع، كما أن Android SDK غير متوفر في بيئة العمل. محاولة `kotlinc` المنفردة دون classpath AndroidX/Compose لا تصلح كاختبار Compile للتطبيق.
- لوحة الإدارة ليست ضمن هذه الدفعة؛ تبويبات الإدارة الـ52 ما زالت مرحلة مستقلة.

## ملفات التعديل الرئيسية

- `app/src/main/java/com/ovelinmall/nativeapp/CustomerExpandedScreens.kt`
- `app/src/main/java/com/ovelinmall/nativeapp/CatalogScreens.kt`
- `app/src/main/java/com/ovelinmall/nativeapp/MainActivity.kt`
- `app/build.gradle.kts`
- `CUSTOMER_NATIVE_ROUTE_COVERAGE_V22.json`
