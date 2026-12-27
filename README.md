# Nağmedar 1.6.0: kişisel sürüm (şifreli)

| | |
| --- | --- |
| Sürüm | 1.6.0 |
| versionCode | 14010606 |
| Kaynak | master @ f3de10c53ac2d66a7ec3efa9d68bf1d02f28cfea (run 52099760025) |
| APK SHA-256 | `5217effafdf1ab01300dd64a2810e089fa8b1d0911a322b509deac2aaf5d6250` |
| APK boyutu | 95,8 MB (100414017 bayt) |
| Uygulama kimliği | `app.nagmedar.debug`: yüklü debug derlemesinin üzerine güncelleme olarak kurulur |
| İmza | depodaki ortak debug anahtarı (SHA-256 `d094907b020a7f3ee143b53c7be0874c33543b51bf3ebe32943df576a9fecbbc`) |
| ABI | arm64-v8a (Galaxy S24, Galaxy Tab S11 Ultra) |
| targetSdk | 37 |

Bu dalda yalnızca şifreli dosyalar durur: `envelope.bin` (APK'nın parolası ve SHA-256 özeti,
teslim anahtarının açık yarısıyla RSA-OAEP-SHA256) ve `apk.enc.part*` (APK, AES-256-CBC,
PBKDF2 100000 yineleme, 90 MB'lık parçalar). Açmak için `delivery.key` gerekir; adımlar
depodaki [buildsystem/release/README.md](https://github.com/hesaplarimdijital-coder/vlc-android/blob/master/buildsystem/release/README.md) dosyasında.
