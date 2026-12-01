# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

-keep class com.vezcerta.saudedigital.network.PacienteSessao { *; }
-keep class com.vezcerta.saudedigital.screens.login.LoginRequest { *; }
-keep class com.vezcerta.saudedigital.screens.login.LoginResponse { *; }
-keep class com.vezcerta.saudedigital.screens.login.ApiErrorResponse { *; }
-keep class com.vezcerta.saudedigital.screens.cadastro.CadastroRequest { *; }
-keep class com.vezcerta.saudedigital.screens.fila.ProfissionalFilaDto { *; }
-keep class com.vezcerta.saudedigital.screens.fila.PacienteFila { *; }
-keep class com.vezcerta.saudedigital.screens.fila.FilaResponseDto { *; }
-keep class com.vezcerta.saudedigital.screens.fila.EstimativaResponseDto { *; }
-keep class com.vezcerta.saudedigital.screens.fila.CancelamentoRequest { *; }
-keep class com.vezcerta.saudedigital.screens.fila.CancelamentoResponseDto { *; }
-keep class com.vezcerta.saudedigital.screens.historico.ProfissionalHistoricoDto { *; }
-keep class com.vezcerta.saudedigital.screens.historico.ConsultaHistoricoDto { *; }
-keep class com.vezcerta.saudedigital.screens.historico.HistoricoResponseDto { *; }
