-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

-keep class com.rescatapp.core.data.remote.** { *; }

-keep class com.rescatapp.core.model.DetalleItemPedido { *; }
-keep class com.rescatapp.core.model.Categoria { *; }
-keep class com.rescatapp.core.model.EstadoPedido { *; }
-keep class com.rescatapp.core.model.EstadoPagoSimulado { *; }
-keep class com.rescatapp.core.model.RolUsuario { *; }
-keep class com.rescatapp.core.model.TipoNotificacion { *; }

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn org.osmdroid.**
-dontwarn org.slf4j.**
