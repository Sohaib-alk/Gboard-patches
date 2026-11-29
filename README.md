<h1 align="center">Gboard Patches — Arabic PC Edition</h1>

<p align="center">
  حزمة تعديلات Morphe لتطبيق Gboard تركز على تجربة الكتابة العربية بنمط الكمبيوتر (تخطيط عربي سعودي كامل + تحكم متقدم في المسافة والأرقام)، مع الحفاظ على جميع المميزات العالمية من المشروع الأصلي.
</p>

<p align="center">
  Morphe patches for Gboard featuring a dedicated <strong>Arabic PC Layout &amp; Input</strong> experience, while preserving all upstream enhancements from <code>jasonwu1994/Gboard-patches</code>.
</p>

<p align="center">
  <a href="https://github.com/Sohaib-alk/Gboard-patches/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/Sohaib-alk/Gboard-patches?display_name=tag&label=Release&style=for-the-badge"></a>
  <a href="https://morphe.software/add-source?github=Sohaib-alk/Gboard-patches"><img alt="Add to Morphe" src="https://img.shields.io/badge/Morphe-Add%20Source-00A8FF?style=for-the-badge"></a>
  <a href="https://github.com/Sohaib-alk/Gboard-patches/blob/main/LICENSE"><img alt="License" src="https://img.shields.io/badge/License-GPLv3-green?style=for-the-badge"></a>
</p>

---

## الإضافة السريعة في Morphe / Quick Install

أضف هذا المستودع كمصدر (Source) في تطبيق **Morphe**:

- **إضافة مباشرة بضغطة واحدة:** [Open in Morphe](https://morphe.software/add-source?github=Sohaib-alk/Gboard-patches)
- **أو أضف الرابط يدوياً في Morphe:**
  ```
  https://github.com/Sohaib-alk/Gboard-patches
  ```
- **إصدار Gboard المدعوم حالياً:** `18.5.4.993608717-release-arm64-v8a`

---

## التعديلات العربية الجديدة (`Arabic PC Layout & Input`)

جميع هذه الخيارات مدمجة في باتش واحد مفعّل افتراضياً، ويمكنك التحكم بكل خيار منها وتشغيله أو إيقافه مباشرة من داخل إعدادات Gboard عبر:
**`Patches → Keyboard Layout → Arabic PC Layout & Input`**

### 1. تخطيط عربي (السعودية) مطابق لكيبورد الكمبيوتر + تثبيت صف الأرقام
يثبّت صف الأرقام العلوي بشكل دائم في التخطيط العربي مع وضع حرف **`ذ`** في أقصى اليسار وحرف **`د`** في أقصى اليمين، وترتيب الصفوف الثلاثة بـ 11 زراً نظيفة ومريحة:

```text
Row 1 (مثبت):  ذ   1   2   3   4   5   6   7   8   9   0   د
Row 2:         ض   ص   ث   ق   ف   غ   ع   ه   خ   ح   ج
Row 3:         ش   س   ي   ب   ل   ا   ت   ن   م   ك   ط
Row 4:         ئ   ء   ؤ   ر   لا  ى   ة   و   ز   ظ   ⌫
```
- عند التحويل للغة الإنجليزية أو أي لغة أخرى، يختفي `ذ` و `د` تلقائياً ويعود الكيبورد طبيعياً.

### 2. السحب يمين ويسار على المسافة لتبديل اللغة
- اسحب يميناً أو يساراً على زر المسافة (**Spacebar**) لتبديل لغة الكيبورد بسرعة، مع أسهم خفيفة `‹ العربية ›` على المسافة.

### 3. إخفاء زر تغيير اللغة (الكرة الأرضية)
- إزالة زر الكرة الأرضية من الصف السفلي وتوسيع زر المسافة تلقائياً للاستفادة من المساحة.

### 4. فتح لوحة الأرقام الكبيرة (3 صفوف) مباشرة
- الضغط على زر **`؟٣٢١` / `?123`** يفتح لوحة الأرقام الكبيرة (3 صفوف `1–9` و `0` والعمليات الحسابية `+ - * /`) مباشرة بدلاً من الرموز.
- للانتقال إلى الرموز، اضغط على زر **`!?#`** داخل لوحة الأرقام.

### 5. التبديل بين الأرقام الإنجليزية والعربية
- خيار داخل الإعدادات (`Numeral style`) للتبديل الفوري بين:
  - **English (`0–9`)**
  - **Arabic (`٠–٩`)**
  - **System default**
- يطبّق التبديل على صف الأرقام العلوي وعلى لوحة الأرقام الكبيرة معاً.

---

## المميزات الأخرى المحفوظة من المشروع الأصلي / Included Patches

يحافظ هذا المستودع على جميع الباتشات الموجودة في `jasonwu1994/Gboard-patches` دون حذف أي ميزة:

<details>
  <summary><strong>عرض قائمة المميزات الكاملة (40+ Patch)</strong></summary>

- **Clipboard Enhancements**: زيادة مدة حفظ الحافظة، عدد العناصر، عدد الأعمدة، عدّاد انتهاء الصلاحية، زر تحديد الكل، ورفع حد الأحرف.
- **Web Clipboard & FTP Server**: مزامنة الحافظة والصور والملفات مع الكمبيوتر عبر نفس الشبكة المحلية (LAN).
- **Custom Theme & Frosted Glass**: استيراد ثيمات Rboard المخصصة وتفعيل تأثير الزجاج الضبابي (Android 12+).
- **Floating Web Search**: فتح نافذة بحث ويب عائمة مباشرة من داخل الكيبورد.
- **Toolbar Editing Buttons & Long-Press Shortcuts**: أزرار تحرير النص واختصارات الضغط المطوّل.
- **Swipeable Custom Top Row**: سحب الصف العلوي أفقياً لإظهار اختصارات نصوص أو سكربتات JavaScript مخصصة.
- **Simple Calculator**: آلة حاسبة فورية داخل شريط الاقتراحات لأي عملية حسابية تكتبها.
- **Incognito Mode Toggle**: زر سريع لتفعيل وضع التصفح الخفي في الشريط العلوي.
- **Custom Symbols & Emojis Tab Order**: تبويب رموز مخصص وترتيب تبويبات الإيموجي والملصقات.
- **Swipe Down to Dismiss & Shift + Backspace Forward Delete**.
- **G Logo on Spacebar & Rounded Keyboard Panel**: تخصيص شعار المسافة وتدوير زوايا لوحة الكيبورد.
- **Backup & Restore**: نسخ احتياطي واستعادة كاملة لإعدادات الباتشات وبيانات Gboard.
- **Gboard Feature Unlocks**: AI Writing Tools، Advanced Voice Typing، Grammar Checker، Smart Compose، Split Keyboard، Cursor Trackpad Mode، Keypress Vibration Intensity، Key Shape Selection، Developer Options، Package Rename.

<details>
  <summary><code>Long-Press Editing Shortcuts</code></summary>

  Add Select all, Undo, Copy, Cut, Paste, and Redo long-press shortcuts to English QWERTY and Zhuyin.
</details>

<details>
  <summary><code>Latin Globe Key Ignore Interval</code></summary>

  Add an independent English globe key ignore interval override for post-typing language-switch delay.
</details>

<details>
  <summary><code>Enable OCR / Scan Text</code></summary>

  Enable the OCR / Scan Text feature with Latin, Chinese, Japanese, Korean, and Devanagari recognition backends.
</details>

<details>
  <summary><code>Use Bluetooth Microphone</code></summary>

  Enables the <code>Voice typing &gt; Use Bluetooth microphone</code> setting and its related rollout gate.
</details>

</details>

---

## Install

Add this repository as a Morphe source:

- [Open in Morphe](https://morphe.software/add-source?github=Sohaib-alk/Gboard-patches)
- Or manually add `https://github.com/Sohaib-alk/Gboard-patches`

---

## البناء والتطوير / Build

يتم البناء وإصدار ملفات `.mpp` تلقائياً عبر **GitHub Actions** عند الدفع أو إنشاء Tag (مثل `v4.6.0`).

للبناء محلياً، أضف بيانات GitHub Packages (`read:packages`) في `~/.gradle/gradle.properties` (`gpr.user` و `gpr.key`) ثم شغّل:

```bash
./gradlew :patches:buildAndroid generatePatchesList
```

### إصدار نسخة جديدة / Releasing

1. اكتب ملاحظات الإصدار في `RELEASE_NOTES.md` (اذكر رقم الإصدار فيها، مثل `v4.8.4`).
2. غيّر `version` في `gradle.properties`.
3. ادفع إلى `main` ثم ادفع الـ Tag: `git tag v4.8.4 && git push origin v4.8.4`.

لا تعدّل `patches-bundle.json` أو `patches-list.json` أو `CHANGELOG.md` يدوياً: سير عمل الإصدار يحدّثها على `main` بعد رفع ملف `.mpp`، حتى لا يرى Morphe إصداراً غير موجود.

Write the notes in `RELEASE_NOTES.md`, bump `gradle.properties`, push, then push the tag. The release workflow publishes `patches-bundle.json`, `patches-list.json` and `CHANGELOG.md` to `main` only after the `.mpp` is attached to the release.

---

## الحقوق والترخيص / Credits & License

- مبني على المشروع الرائع [`jasonwu1994/Gboard-patches`](https://github.com/jasonwu1994/Gboard-patches).
- مرخّص بموجب رخصة **[GNU General Public License v3.0](LICENSE)**.
