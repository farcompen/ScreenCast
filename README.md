# ScreenCast

Android telefon -> Android TV / Xiaomi TV Box ekran yansıtma prototipi.

## Uygulamalar
- `sender`: Android telefon uygulaması.
- `receiver`: Android TV / TV Box uygulaması.

## Çalışma
Telefon ve TV aynı Wi-Fi/LAN üzerinde olmalıdır. Receiver UDP 37020 ile keşif, TCP 37021 ile H.264 stream kabul eder.

## Build
GitHub Actions `Build ScreenCast APKs` workflow'u iki debug APK üretir.

> Bu ilk prototiptir. Sonraki aşamada cihaz adı/QR eşleştirme, ses, yeniden bağlanma, adaptif çözünürlük, bitrate kontrolü ve daha sağlam H.264 codec config yönetimi eklenmelidir.
