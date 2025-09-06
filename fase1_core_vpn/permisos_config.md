# Permisos y Configuración - Checklist de Implementación

## 📋 **Tareas de Implementación**

### AndroidManifest.xml
- [ ] Agregar permiso `android.permission.INTERNET`
- [ ] Agregar permiso `android.permission.FOREGROUND_SERVICE`
- [ ] Agregar servicio VPN con intent-filter correcto
- [ ] Configurar `android:permission="android.permission.BIND_VPN_SERVICE"`

### Solicitud de permisos VPN
- [ ] Implementar método para preparar VPN intent
- [ ] Solicitar permiso VPN al usuario con `VpnService.prepare()`
- [ ] Manejar resultado de solicitud de permiso
- [ ] Mostrar diálogo explicativo antes de solicitar permiso

### Configuración de red
- [ ] Definir constantes de configuración (IP ranges, DNS)
- [ ] Crear clase `VpnConfig` para parámetros de red
- [ ] Validar configuración antes de iniciar VPN
- [ ] Manejo de errores de configuración

### Configuración de seguridad
- [ ] Configurar apps permitidas (whitelist básica)
- [ ] Configurar apps denegadas si es necesario
- [ ] Configuración de MTU apropiada

## 🔧 **Detalles Técnicos**

### AndroidManifest.xml cambios
```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />

<service
    android:name=".vpn.AdBlockVpnService"
    android:permission="android.permission.BIND_VPN_SERVICE"
    android:exported="false">
    <intent-filter>
        <action android:name="android.net.VpnService" />
    </intent-filter>
</service>
```

### Código de solicitud de permisos
```kotlin
class VpnPermissionManager(private val activity: Activity) {
    fun requestVpnPermission(): Boolean
    fun onVpnPermissionResult(requestCode: Int, resultCode: Int, data: Intent?)
    private fun showVpnPermissionDialog()
}
```

### Configuración VPN
```kotlin
data class VpnConfig(
    val session: String = "AdBlockVPN",
    val vpnAddress: String = "10.0.0.2",
    val vpnAddressPrefixLength: Int = 24,
    val dnsServers: List<String> = listOf("8.8.8.8", "1.1.1.1"),
    val routes: List<Pair<String, Int>> = listOf("0.0.0.0" to 0),
    val mtu: Int = 1500
)
```

## 📝 **Testing**

### Tests unitarios
- [ ] Test de validación de configuración VPN
- [ ] Test de constantes de red
- [ ] Test de VpnConfig data class

### Tests de integración
- [ ] Test de solicitud de permisos VPN
- [ ] Test de manejo de resultado de permisos
- [ ] Test de configuración aplicada correctamente

### Tests manuales
- [ ] Primera instalación - solicitud de permiso VPN
- [ ] Permitir permiso VPN y verificar funcionamiento
- [ ] Denegar permiso VPN y verificar manejo de error
- [ ] Reinstalar app y verificar persistencia de permisos

## 🐛 **Debugging**

### Logs importantes
- [ ] Log de solicitud de permisos VPN
- [ ] Log de resultado de permisos (granted/denied)
- [ ] Log de configuración VPN aplicada
- [ ] Log de errores de configuración

### Verificaciones
- [ ] Verificar permisos en manifest con `adb shell dumpsys package`
- [ ] Verificar configuración VPN activa con `ip addr show`
- [ ] Verificar DNS configuration

## ✅ **Criterios de Aceptación**

- [ ] AndroidManifest.xml tiene todos los permisos necesarios
- [ ] App solicita permiso VPN correctamente
- [ ] Usuario puede otorgar/denegar permiso VPN
- [ ] Configuración VPN se aplica correctamente
- [ ] Manejo elegante cuando permiso es denegado
- [ ] No hay warnings de security en Android Studio

## 🚨 **Consideraciones de Seguridad**

- [ ] No hardcodear credenciales o tokens
- [ ] Validar toda entrada de configuración
- [ ] Manejar apropiadamente casos de permiso denegado
- [ ] No solicitar permisos innecesarios

## 🔄 **Estado**

**Progreso**: 0/20 tareas  
**Estado**: ⏳ Pendiente  
**Asignado a**: TBD  
**Fecha inicio**: TBD  
**Fecha fin estimada**: TBD  

## 📂 **Archivos a crear/modificar**

- `app/src/main/AndroidManifest.xml` (modificar)
- `app/src/main/java/com/lacs/addblocktest/vpn/VpnPermissionManager.kt`
- `app/src/main/java/com/lacs/addblocktest/config/VpnConfig.kt`
- `app/src/main/java/com/lacs/addblocktest/utils/SecurityUtils.kt`

---

**Actualizado**: 5 de septiembre de 2025
