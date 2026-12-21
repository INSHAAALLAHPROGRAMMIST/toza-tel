# TozaTel

**Reklamasiz, internetsiz Android tozalagichi.** [TozaPC](https://github.com/INSHAAALLAHPROGRAMMIST/toza-pc)ning telefon uchun ukasi: chiqindi va katta fayllarni topadi, ilovalarni hajmi bo'yicha ko'rsatadi, shubhali huquqlarga ega ilovalardan ogohlantiradi.

[TozaTel sahifasi](https://asqotar.uz/ilova/toza-tel/)

<img src="docs/ekran-tozalash.png" width="260" alt="Ekran rasmi"> <img src="docs/ekran-dasturlar.png" width="260" alt="Ekran rasmi">

Ilovada **internet ruxsati umuman yo'q**, shuning uchun u hech qayerga ma'lumot yubora olmaydi. Buni har bir yig'ishda GitHub avtomatik tekshiradi.

## Imkoniyatlar

| Sahifa | Nima qiladi |
|---|---|
| **Bosh sahifa** | Xotira holati, so'nggi 14 kunda o'rnatilgan ilovalar, ekran, SMS yoki bildirishnomalarni o'qiy oladigan ilovalar, o'chirishlar jurnali |
| **Tozalash** | `.tmp`, `.log`, eskizlar keshi, bo'sh papkalar, chala yuklamalar, `.apk` fayllar; ilovalar keshi uchun tizim oynasi (Android 11+) |
| **Dasturlar** | Hajm, kesh, o'rnatilgan va ishlatilgan sana bo'yicha saralash; telefon bilan yoqiladiganlar; qayerdan o'rnatilgani; sozlamalarini ochish va o'chirish |
| **Katta fayllar** | 50 MB dan katta fayllar |

## Nima qila olmaydi

Android xavfsizlik qoidalari tufayli oddiy ilova boshqa ilovaning ichki fayllariga tega olmaydi va uni majburan to'xtata olmaydi. "Telefonni tezlatish" yoki "RAM tozalash" tugmasi ataylab yo'q: bunday tugmalar amalda foyda bermaydi.

## Ilova qayerdan o'rnatilgani

Play Market, boshqa do'kon, messenjer, fayl menejeri yoki brauzer Android aytgan ma'lumot bo'yicha ko'rsatiladi. APK fayl tizimning o'rnatish oynasi orqali o'rnatilgan bo'lsa, uni qaysi ilovada (Telegram yoki fayl menejeri) ochganingizni Android aytmaydi: "APK fayldan" deb yoziladi. Android 11 dan eski telefonlarda bu ma'lumot kamroq ishonchli: "Play Market" yozuvini APK ochgan ilova o'zi yozdirishi mumkin.

## Maxsus huquqli ilovalar

Bosh sahifada ekranni o'qiy oladigan va boshqaradigan, qurilma administratori bo'lgan, bildirishnomalarni yoki SMS'ni o'qiy oladigan ilovalar ko'rsatiladi. SMS belgisi faqat ruxsat haqiqatan berilgan bo'lsa chiqadi.

Cheklovlar:

- Tizim ilovalari bu ro'yxatga kirmaydi.
- Ro'yxatda turishi ilova zararli degani emas: TozaTel antivirus emas, ilovalarning nima qilayotganini tekshirmaydi.
- Ro'yxatning bo'shligi telefon toza degani emas: boshqa turdagi huquqlar bu yerda ko'rsatilmaydi.

## Xavfsizlik

- Hech narsa o'z-o'zidan o'chmaydi: har safar tasdiq so'raladi.
- `Android/` papkasidagi (boshqa ilovalarning) fayllar chiqindi sifatida o'chirilmaydi.
- Katta fayllarning hech biri oldindan belgilanmaydi.
- O'chirilgan har bir fayl ilova ichidagi jurnalga yoziladi.
- O'chirilgan faylni qaytarib bo'lmaydi.

## O'rnatish

[Releases](../../releases) sahifasidan `TozaTel.apk` ni telefonga yuklab oling va oching. Android "noma'lum manbadan o'rnatish"ga ruxsat so'raydi. Android 8.0 va undan yangi versiyalarda ishlaydi.

Ilova so'raydigan ruxsatlar:

- **Barcha fayllarga kirish**: chiqindi va katta fayllarni topish uchun.
- **Foydalanish statistikasi** (ixtiyoriy): ilovalarning to'liq hajmi va oxirgi ishlatilgan sanasi uchun.

## Yig'ish

APK GitHub Actions'da yig'iladi ([build.yml](.github/workflows/build.yml)): sinovlar o'tadi, APK yig'iladi, so'ng Android 10 va 14 emulyatorlarida haqiqatan ochib, tozalab tekshiriladi.

## Litsenziya

[Hippocratic License 3.0](LICENSE) (Copyleft va Military Activities modullari) va muallifning qo'shimcha shartlari. Bu **ochiq manba (open source) litsenziyasi emas**. O'zbekcha tushuntirish: [LICENSE-uz.md](LICENSE-uz.md); huquqiy kuchi inglizcha matnda.

---

## In English

**TozaTel** is an ad-free Android cleaner with no internet permission. It finds junk and large files, lists apps by size, and flags apps holding powerful permissions. The UI is in Uzbek. APKs are built by GitHub Actions. Licensed under the Hippocratic License 3.0 plus additional terms (not an OSI open-source license).
