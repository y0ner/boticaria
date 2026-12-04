# Reglas de R8/ProGuard específicas de Boticaria.
# Room, Lifecycle, Fragment y Material ya incluyen sus propias reglas de consumidor.
# Las entidades de Room no requieren conservar sus nombres porque room-compiler genera acceso directo en compilación.

# Conserva el constructor sin argumentos de la implementación generada de RoomDatabase en modo R8 completo.
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
