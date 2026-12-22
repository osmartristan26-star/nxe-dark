# NXE Dark

Launcher estilo Xbox 360 + salvapantallas "Cielo de Toluca" para Android TV.

## Instalación

1. Descarga el APK desde Actions → Build APK → artifacts → `nxe-dark-apk`.
2. Conecta por ADB: `adb connect IP:PUERTO`
3. Instala: `adb install -r app-debug.apk`
4. Abre el launcher: `adb shell am start -n com.nxedark.tv/.MainActivity`
5. Prueba el salvapantallas: `adb shell am start -n com.nxedark.tv/.SkyPreviewActivity`

## Desinstalar

`adb uninstall com.nxedark.tv`
