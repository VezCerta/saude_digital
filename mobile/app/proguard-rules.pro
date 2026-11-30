# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

-keep class com.vezcerta.saudedigital.network.PacienteSessao { *; }
-keep class com.vezcerta.saudedigital.screens.login.LoginRequest { *; }
-keep class com.vezcerta.saudedigital.screens.login.LoginResponse { *; }
-keep class com.vezcerta.saudedigital.screens.login.ApiErrorResponse { *; }
-keep class com.vezcerta.saudedigital.screens.fila.PacienteFila { *; }
