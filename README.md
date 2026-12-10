# RippleFiles (Java) — Skyline Ledger

مدير ملفات Android بلغة Java.

## الميزات
- تصفح الملفات المحلية، تحديد متعدد (ضغط مطوّل)، استخراج ZIP، إعادة تسمية دفعية، حذف
- عرض PDF (PdfRenderer) وDOCX (نص)
- تحليل المساحة بشرائط متحركة
- **Google Drive** و**Dropbox**: تصفح، تنزيل (إلى Download/RippleFiles)، رفع، تسجيل خروج
- **MEGA**: هيكل جاهز فقط (يحتاج MEGA SDK الرسمي)
- تصميم **Skyline Ledger**: أفق مدينة متحرك (مبانٍ تنمو، نوافذ تومض، بارالاكس مع التمرير)،
  بطاقات بزوايا مقطوعة، ترقيم دفتري، خطوط Serif/Mono، حركة دخول متتابعة، ارتداد نابضي عند اللمس،
  انتقالات بين الشاشات
- تخصيص: السمة، الخط، نمط الزوايا وحجمها، حجم الخط، لون التمييز

## التشغيل
Android Studio ← Open ← Sync ← Run.

## إعداد التخزين السحابي (مرة واحدة)
عدّل `CloudConfig.java`:

### Google Drive
1. console.cloud.google.com ← أنشئ مشروعاً ← فعّل **Google Drive API**.
2. OAuth consent screen، ثم Credentials ← OAuth client ID ← نوع **Android**
   (package: `com.example.ripplefiles` + بصمة SHA-1) وفعّل **Enable custom URI scheme** في الإعدادات المتقدمة.
3. ضع الـ Client ID في `GOOGLE_CLIENT_ID`.
> نطاق `drive` الكامل "مقيّد" عند Google: للاستخدام العام يلزم تحقق (verification)، وللتجربة أضف نفسك كمستخدم اختبار.

### Dropbox
1. dropbox.com/developers/apps ← Create app ← Scoped access ← Full Dropbox.
2. Permissions: `files.metadata.read`, `files.content.read`, `files.content.write`.
3. في Redirect URIs أضف: `ripplefiles://dropbox`
4. ضع App key في `DROPBOX_APP_KEY`.

### MEGA
MEGA تشفّر من جهة العميل، لذا تحتاج مكتبة MEGA SDK الرسمية (native). نفّذ `MegaProvider` عبر `MegaApiAndroid`.

## ملاحظات أمان
- الرموز تُخزَّن مشفّرة (EncryptedSharedPreferences + Keystore).
- OAuth بـ PKCE بدون أي سر مضمّن في التطبيق.
- `MANAGE_EXTERNAL_STORAGE` يتطلب تبريراً عند النشر على Google Play.
