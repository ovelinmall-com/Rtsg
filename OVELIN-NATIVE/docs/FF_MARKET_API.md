# Free Fire Market — واجهة السيرفر المطلوبة

التطبيق حالياً يخزّن كل شيء محلياً داخل `FFMarket.kt` (ذاكرة الجهاز فقط). كل نقطة تحتاج ربط موسومة بـ `SERVER:`.
الأدمن يظهر باسم **الدعم الفني** (id = -1) مع شارة زرقاء موثّقة.

## 1) المربعات (Offer slots) — 10 مربعات
- `GET  /api/ff-market/slots` → `[{index:1..10, price:number(0=مجاني), capacity:int}]`
- `PUT  /api/admin/ff-market/slots` (أدمن) body: `[{index, price, capacity}]`
- المربع 1 يدور تلقائياً كل ثانيتين (يسار → يمين) في التطبيق.

## 2) الرفع
- `POST /api/ff-market/listings` (multipart/JSON): `slot,name,price,images[],stats{},description,features[]`
  - السيرفر يتأكد أن المربع غير ممتلئ، يخصم `slots[slot].price` من محفظة العميل (الأدمن مجاناً)، رصيد غير كاف → 402 + رسالة.
- `GET /api/ff-market/listings` → الحسابات المتاحة (`status: available|reserved|sold`)
- `DELETE /api/admin/ff-market/listings/:id`

## 3) الشراء
- `POST /api/ff-market/purchases {accountId}`
  1. يتحقق أن `wallet.balance >= price` وإلا يرفض.
  2. يحجز الحساب (`reserved`) وينشئ محادثة (buyer, seller, الدعم) + رسالة نظام.
  3. يدفع push للمشتري والبائع (forced entry).

## 4) المحادثات
- `GET  /api/ff-market/threads` (عميل: محادثاته فقط، أدمن: الكل)
- `GET  /api/ff-market/threads/:id/messages?since=` (polling أو WebSocket)
- `POST /api/ff-market/threads/:id/messages` : `kind=text|image|voice`, `text` أو ملف, `durMs`.
  - إذا كان المرسل مخفياً (`hidden`) تُخزَّن الرسالة مع `hiddenFor=[الطرف الآخر]`.
  - بعد الإرسال: دفع push + إجبار فتح المحادثة لباقي العملاء غير المخفي عنهم.
- `POST /api/ff-market/threads/:id/read` → `readBy` (علامة ✓ / ✓✓)
- `POST /api/ff-market/threads/:id/typing {on}` (نقاط الكتابة الثلاث)
- `GET  /api/ff-market/presence` → `support_online` ("نشط الآن في الدعم")
- `POST /api/admin/ff-market/threads/:id/join` (زر مراسلة)
- `POST /api/admin/ff-market/threads/:id/hide {userId,on}` → ينشئ رسالتي نظام موجهتين (`onlyFor`): واحدة للمخفي "قمت بإخفاء رسائلك…" وأخرى للطرف الآخر "قمت بإخفاء الرسائل… لطلب بيانات".
- `POST /api/admin/ff-market/threads/:id/sold` → الحساب `sold` ويختفي من القائمة فوراً، خصم المشتري وإيداع للبائع.
- `DELETE /api/admin/ff-market/threads/:id` → حذف كامل (رسائل + صور + تسجيلات) بلا أثر؛ التطبيق يطلب تأكيدين.

## 5) الإجبار على الدخول
مستخدم داخل التطبيق: polling/WebSocket لـ `forceFor`. خارج التطبيق: push بـ route `/chat/:id` (الموجود `Push.route`).

## 6) كل لعبة لها سوقها (نسخة لكل لعبة)
كل الـ endpoints أعلاه تأخذ `game` (مفتاح اللعبة مثل `free-fire`, `pubg`, `cod`…؛ نفس مفاتيح `GAMES` في التطبيق):
- المربعات والأسعار والسعات **منفصلة لكل لعبة**: `GET /api/ff-market/slots?game=`، `PUT /api/admin/ff-market/slots` مع `game`.
- `listings` و`threads` يحملان حقل `game`؛ `GET .../threads?game=` للأدمن.
- مسارات التطبيق: `/accounts/{game}` و`/accounts/{game}/upload` (مسار `/freefire-accounts` ما زال يعمل لـ free-fire).

## 7) موافقة الأدمن على الرفع
- رفع العميل ينشئ listing بحالة `pending` (لا يظهر في القائمة).
- `POST /api/admin/ff-market/listings/:id/approve` → يظهر في اللعبة/المربع.
- `POST /api/admin/ff-market/listings/:id/reject` → يُحذف ويُرد رسم الرفع للمحفظة.
- رفع الأدمن يُعتمد مباشرة.

## 8) اشتراكات المنصات (Subscriptions market)
- الخطط من `SubCatalog.kt` (أسعار رسمية بالدولار، تاريخ 2026-12-30) والسعر قابل للتعديل من الأدمن:
  - `GET /api/subs-market/plans` / `PUT /api/admin/subs-market/plans {platform, planId, price}`
- الشراء: `POST /api/subs-market/purchases {platform, planId}`
  1. يتحقق من رصيد المحفظة وإلا يرفض.
  2. ينشئ محادثة `type=sub` (العميل + الدعم الفني فقط) ويُجبر العميل على الدخول.
  3. يضيف رسالة نوع `link` **ظاهرة للأدمن فقط** (تبدو مرسلة من العميل): وصف الاشتراك والخطة + رابط الصفحة الرسمية للاشتراك (`officialUrl`). لا تُرسَل للعميل أبداً.
- الأدمن يملك زر "مراسلة" واحداً لكل المنصات: `GET /api/admin/ff-market/threads?type=sub`.
- نفس نظام المحادثة: صوت، صور، قراءة، كتابة، نشط الآن، إنهاء بتأكيدين.
- الزر العائم الأحمر "محادثاتي": يظهر للعميل في كل الشاشات ما دامت له محادثة مفتوحة، ويختفي بعد `DELETE .../threads/:id` من الأدمن.
