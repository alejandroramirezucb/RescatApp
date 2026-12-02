# Reglas de R8 / ProGuard para RescatApp

# Conservar atributos necesarios para Retrofit y Gson
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Clases de TypeToken para Gson
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# DTOs remotos e interfaz Retrofit (Supabase PostgREST / RPC / Auth)
-keep class com.rescatapp.core.data.remote.** { *; }

# Modelos serializados con Gson o enums persistidos por nombre
-keep class com.rescatapp.core.model.DetalleItemPedido { *; }
-keep class com.rescatapp.core.model.Categoria { *; }
-keep class com.rescatapp.core.model.EstadoPedido { *; }
-keep class com.rescatapp.core.model.EstadoPagoSimulado { *; }
-keep class com.rescatapp.core.model.RolUsuario { *; }
-keep class com.rescatapp.core.model.TipoNotificacion { *; }

# Evitar warnings de dependencias opcionales de OkHttp / Retrofit / Osmdroid
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn org.osmdroid.**
-dontwarn org.slf4j.**
