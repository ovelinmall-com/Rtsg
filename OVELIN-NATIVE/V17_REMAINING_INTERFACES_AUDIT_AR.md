# OVELIN Native v17 — تقرير مراجعة الواجهات المتبقية

## نطاق المراجعة
تمت مراجعة تعريفات المسارات في `artifacts/ovelin/src/App.tsx`، وأقسام لوحة الإدارة في `src/pages/admin/dashboard.tsx`، وربط المسارات في `MainActivity.kt`، وجسر عرض المصدر الأصلي في `WebFallbackScreen.kt`.

## النتيجة الفعلية
- إجمالي مسارات React الأصلية: **66**؛ صفحات العميل: **53**؛ مسارات الإدارة المستقلة: **13**.
- المسارات التي لها شاشة Compose Native في التوجيه الحالي: **11**.
- المسارات التي تستخدم بناء React الأصلي المحلي داخل APK عبر WebView: **55**.
- تبويبات لوحة الإدارة المعرفة في المصدر: **52**، ويتم فتح لوحة المصدر الأصلية على `/admin` بدلاً من لوحة Native المختصرة.
- ملفات البناء الأمامية الموجودة في APK: **400**؛ مفقودة: **0**؛ إضافية عن المصدر: **0**؛ مختلفة بايتياً عن المصدر: **0**.

## الصفحات المتبقية التي تعرض React الأصلي داخل التطبيق
هذه الصفحات ليست إعادة كتابة Kotlin/Compose؛ يتم تحميل واجهاتها ومكونات التفاعل الأصلية من حزمة React الإنتاجية المأخوذة من `dist/public` والمضمنة في APK، مع توجيه طلبات `/api` و`/socket.io` إلى خادم OVELIN. هذا الاختيار يحافظ على التصميم الأصلي ولا يستبدله بواجهة مخترعة.

- `/` — Compose Native
- `/posts` — Original React bundle in APK WebView
- `/categories` — Compose Native
- `/category/:slug` — Compose Native
- `/product/:id` — Compose Native
- `/cart` — Original React bundle in APK WebView
- `/cart-success/:orderId` — Compose Native
- `/login` — Compose Native
- `/register` — Compose Native
- `/auth/google/callback` — Original React bundle in APK WebView
- `/forgot-password` — Compose Native
- `/reset-password` — Compose Native
- `/verify-email` — Compose Native
- `/account` — Original React bundle in APK WebView
- `/developer-api` — Original React bundle in APK WebView
- `/my-codes` — Compose Native
- `/freefire` — Original React bundle in APK WebView
- `/freefire-accounts` — Original React bundle in APK WebView
- `/pubg` — Original React bundle in APK WebView
- `/cod` — Original React bundle in APK WebView
- `/coc` — Original React bundle in APK WebView
- `/cr` — Original React bundle in APK WebView
- `/ml` — Original React bundle in APK WebView
- `/fc` — Original React bundle in APK WebView
- `/fn` — Original React bundle in APK WebView
- `/vl` — Original React bundle in APK WebView
- `/bs` — Original React bundle in APK WebView
- `/hok` — Original React bundle in APK WebView
- `/sg` — Original React bundle in APK WebView
- `/rb` — Original React bundle in APK WebView
- `/gi` — Original React bundle in APK WebView
- `/game/:slug` — Original React bundle in APK WebView
- `/social2/:slug` — Original React bundle in APK WebView
- `/wallet` — Original React bundle in APK WebView
- `/orders` — Original React bundle in APK WebView
- `/referrals` — Original React bundle in APK WebView
- `/support` — Original React bundle in APK WebView
- `/support/new` — Original React bundle in APK WebView
- `/support/:id` — Original React bundle in APK WebView
- `/lounge` — Original React bundle in APK WebView
- `/transfers` — Original React bundle in APK WebView
- `/security` — Original React bundle in APK WebView
- `/help` — Original React bundle in APK WebView
- `/notifications` — Original React bundle in APK WebView
- `/wishlist` — Original React bundle in APK WebView
- `/gift-cards` — Original React bundle in APK WebView
- `/status` — Original React bundle in APK WebView
- `/prizes` — Original React bundle in APK WebView
- `/spin` — Original React bundle in APK WebView
- `/flash` — Original React bundle in APK WebView
- `/subscriptions` — Original React bundle in APK WebView
- `/crypto` — Original React bundle in APK WebView
- `/admin/login` — Original React bundle in APK WebView
- `/admin` — Original React bundle in APK WebView
- `/admin/analytics` — Original React bundle in APK WebView
- `/admin/fraud` — Original React bundle in APK WebView
- `/admin/flash-sales` — Original React bundle in APK WebView
- `/admin/subscriptions` — Original React bundle in APK WebView
- `/admin/spin` — Original React bundle in APK WebView
- `/admin/abtests` — Original React bundle in APK WebView
- `/admin/codes` — Original React bundle in APK WebView
- `/admin/smm-services` — Original React bundle in APK WebView
- `/admin/smm-services-2` — Original React bundle in APK WebView
- `/admin/profits` — Original React bundle in APK WebView
- `/admin/freefire-accounts` — Original React bundle in APK WebView
- `/push-debug` — Original React bundle in APK WebView

## تبويبات لوحة الإدارة الـ52 من المصدر

1. `limited-admins`
2. `stats`
3. `analytics`
4. `activity`
5. `users`
6. `active-users`
7. `orders`
8. `freefire-orders`
9. `ff-direct-codes`
10. `fortnite-codes`
11. `valorant-codes`
12. `cod-orders`
13. `cod-pricing`
14. `coc-orders`
15. `coc-pricing`
16. `cr-orders`
17. `cr-pricing`
18. `ml-orders`
19. `ml-pricing`
20. `fc-orders`
21. `fc-pricing`
22. `brawl-orders`
23. `brawl-pricing`
24. `hok-orders`
25. `hok-pricing`
26. `sg-orders`
27. `sg-pricing`
28. `rb-orders`
29. `rb-pricing`
30. `db-usage`
31. `gi-orders`
32. `gi-pricing`
33. `pubg-orders`
34. `pubg-codes`
35. `products`
36. `transactions`
37. `deposit-requests`
38. `payment-methods`
39. `referral-withdrawals`
40. `service-maintenance`
41. `support`
42. `faq`
43. `status`
44. `prizes`
45. `achievements`
46. `travel`
47. `giftcards`
48. `posts`
49. `notify`
50. `system-alerts`
51. `settings`
52. `system`

## إصلاحات v17
- جعل طلبات `/api` و`/socket.io` تتجاوز معالج الأصول المحلية صراحةً حتى لا تُحجب بطريق الخطأ.
- تحسين معالجة المسارات الديناميكية التي لا تقابل ملفات فعلية؛ عند عدم وجود ملف محلي، تُقدّم `index.html` الأصلي لتطبيق React كي يختار صفحة العميل أو الإدارة الصحيحة.
- تمرير صفحات `admin/*` وجميع الصفحات الديناميكية عبر المسار الأصلي، دون عرض شاشة رئيسية بديلة.
- مزامنة ملفات تعريف الارتباط بعد إكمال تحميل صفحة الويب قبل إتاحتها لطلبات الشاشات Native.

## حدود التحقق
- تم التحقق من تطابق ملفات `dist/public` الـمضمّنة مع مصدر المشروع بايتياً باستخدام SHA-256.
- لم يُبنَ APK ولم يُجر اختبار مرئي على جهاز حقيقي، لعدم وجود Gradle أو Android SDK في بيئة التنفيذ.
- الصفحات المسجلة كـ React WebView متاحة داخل تطبيق Android، لكنها **ليست مكتوبة Kotlin/Jetpack Compose**. تحويلها إلى Compose بالكامل يتطلب نقل مكوّنات TSX ونماذج الحالة والـ hooks صفحةً صفحة، وهو أمر مختلف عن تضمين الحزمة الأصلية.
- تعتمد البيانات والمعاملات وتسجيل الدخول والإدارة على اتصال حي بخادم `ovelinmall.com`؛ تضمين ملفات الواجهة لا يجعل الـ API يعمل دون إنترنت.

## الملفات
- `app/src/main/java/com/ovelinmall/nativeapp/WebFallbackScreen.kt` — جسر تشغيل واجهات المصدر الأصلي.
- `app/src/main/assets/ovelin-site/**` — حزمة React الأصلية الإنتاجية.
- `V17_ROUTE_AND_ASSET_COVERAGE.json` — مصفوفة المسارات وتقرير تحقق الأصول.
