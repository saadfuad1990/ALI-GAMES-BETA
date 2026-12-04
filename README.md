# معركة المدار السداسي — مشروع أندرويد

اللعبة كاملة داخل التطبيق وتشتغل بدون إنترنت. ملفات اللعبة موجودة بمجلد app/src/main/assets.

## الطريقة 1: GitHub (بدون ما تنصّب شي)
1. سوّي مستودع جديد على GitHub وارفع كل محتويات هذا المجلد، ومعاها مجلد .github.
2. افتح تبويب Actions، وراح يشتغل "Build APK" تلقائياً (ياخذ حوالي 5 دقائق).
3. لما يخلص، افتح التشغيل ونزّل HexOrbitBattle-apk من قسم Artifacts. بداخله ملف app-debug.apk.

## الطريقة 2: Android Studio
1. افتح المجلد من Android Studio عن طريق File > Open.
2. انتظر حتى تكمل مزامنة Gradle.
3. من Build > Build App Bundle(s) / APK(s) > Build APK(s).
4. الملف يطلع بهذا المسار: app/build/outputs/apk/debug/app-debug.apk

## التنصيب على الموبايل
انقل ملف app-debug.apk للموبايل وافتحه، ووافق على "التثبيت من مصادر غير معروفة".
