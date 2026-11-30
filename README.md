# Budilnik — yengil va chiroyli budilnik (Android)

Samsung Clock / iOS Clock uslubidagi minimal dizayn, Jetpack Compose, kichik APK.

## Imkoniyatlar
- **Budilnik**: iOS uslubidagi aylanma vaqt tanlagich, takrorlash kunlari, nom, ovoz (tizim ovozlari yoki istalgan audio fayl), tebranish, kechiktirish (5–30 daq), asta-sekin kuchayuvchi ovoz, uyg'onish vazifasi (matematika / silkitish), "tez budilnik" (+5/+10/+15/+30/+60 daq), surib o'chirish + "Qaytarish".
- **Jiringlash ekrani**: qulflangan ekran ustida, animatsiyali fon, "to'xtatish uchun suring" slayderi, ovoz tugmalari bilan kechiktirish/to'xtatish, javob bo'lmasa avtomatik kechiktirish.
- **Bildirishnomalar**: 30 daqiqa oldin "yaqinlashayotgan budilnik" (o'tkazib yuborish mumkin), kechiktirilgan va o'tkazib yuborilgan budilnik haqida.
- **Soat**: analog + raqamli soat, jahon soatlari (90+ shahar).
- **Taymer**: halqali progress, presetlar, +1 daqiqa, fon rejimida ishlaydi (bildirishnomada hisob).
- **Sekundomer**: aylanishlar, eng tez/sekin aylanish belgilanadi.
- **Sozlamalar**: tizim/yorug'/qorong'i mavzu, Material You, 12/24 soat, jiringlash davomiyligi va h.k.
- Qayta yoqilgandan keyin budilniklar avtomatik tiklanadi. Google Assistant "budilnik qo'y" buyruqlari (SET_ALARM / SET_TIMER) qo'llanadi.
- Tillar: o'zbek (standart), ingliz, rus.

## Qurish
Talablar: JDK 17, Android SDK (platform 37 avtomatik yuklanadi).

```bash
./gradlew :app:assembleRelease
```

APK: `app/build/outputs/apk/release/app-release.apk`

Telefonga o'rnatish (USB debugging yoqilgan bo'lsa):

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Imzolash kaliti
`keystore/tong-release.jks` va `keystore.properties` (parollar) loyihada yaratilgan. **Ularni yo'qotmang va hech kimga bermang** — ilovani keyinchalik yangilash (shu jumladan Google Play) uchun aynan shu kalit kerak bo'ladi. `keystore.properties` git'ga qo'shilmaydi (.gitignore).

## Texnik
- Kotlin 2.4, Jetpack Compose (BOM 2026.11.01), Material 3, AGP 9.1, minSdk 26 (Android 8.0+), targetSdk 37.
- Ma'lumotlar SharedPreferences + JSON (DB kutubxonasiz), R8 + resurs qisqartirish, faqat vektor ikonkalar.
