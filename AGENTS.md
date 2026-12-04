# Manual operativo para agentes de IA — Boticaria

Rige cómo trabajan los agentes de IA en este repositorio. Si algo de este
archivo choca con una instrucción de un brief, gana este archivo.

Boticaria es una app Android nativa en **Java** (Gradle KTS, minSdk 24,
targetSdk 36, ViewBinding, MVVM con LiveData, Room). Todo es local: sin
servidor ni red. Lee también `docs/arquitectura.md` (contratos: paquetes,
clases, firmas, tablas y recursos) y `docs/diseno.md` (colores, tipografía,
formas y pantallas).

## 1. Roles

| Rol | Quién | Qué hace |
| :--- | :--- | :--- |
| **Humano** | Yoner | Aprueba cada oleada, autoriza los merges y prueba la APK en su celular. |
| **Agente jefe** | Claude Code | Escribe los briefs, crea ramas y *worktrees*, revisa, compila, corre las pruebas, abre los PR y fusiona con autorización. |
| **Agentes trabajadores** | Gemini (CLI `agy`) | Implementan **una tarea por rama**, en su propio *worktree*, tocando solo los archivos de su brief. |

## 2. Flujo (una tarea = una rama = un PR)

1. El jefe crea el *worktree* (`~/Desktop/Projects/worktrees/boticaria-<rama>`) desde la rama base del brief.
2. El trabajador lee `docs/agentes/briefs/<ID>-<tema>.md` y trabaja **solo** en su *worktree*.
3. El trabajador hace commits pequeños y **no hace push**.
4. El jefe revisa (sección 5), compila, corre las pruebas, hace push y abre el PR.
5. Si algo falla, el jefe devuelve el error exacto con archivo y línea; el trabajador corrige en la misma rama.
6. Integración en `dev`; `main` solo recibe cambios después de que el humano prueba la APK.

## 3. Reglas para los trabajadores

1. **Aislamiento:** solo los "Archivos permitidos" del brief. Si hace falta otro, te detienes y lo reportas.
2. **Sin merge, push, rebase ni cambio de rama.**
3. **No compilas ni pruebas.** No ejecutes `./gradlew` (ninguna tarea), `adb`, `sdkmanager` ni `java`: los corre el jefe, uno a la vez (la máquina tiene poca RAM). Sí puedes ejecutar `tool/verificar.sh <rama-base>` todas las veces que quieras y debe terminar sin fallas.
4. **Sin dependencias nuevas** (el *sandbox* no tiene red). Usa solo lo que ya está en `gradle/libs.versions.toml`.
5. **Contratos:** las firmas de `docs/arquitectura.md` se respetan al pie de la letra, aunque la clase que usas la esté escribiendo otro agente en paralelo. No inventes métodos.
6. **Código completo:** sin `TODO`/`FIXME`, métodos vacíos, datos falsos, `catch` vacíos ni `printStackTrace()`.
7. **Pruebas:** toda lógica de `domain/` y `data/` llega con su prueba JUnit 4 en `app/src/test/java/dev/yoner/boticaria/...`. Las de Room y Android usan Robolectric (`@RunWith(RobolectricTestRunner.class)`); el jefe las corre.
8. **Java 11 y Android 7:** sin `record`, `switch` con flechas, bloques de texto `"""` ni `instanceof` con patrón. Sin APIs posteriores a la API 24: nada de `List.of`, `Map.of`, `Set.of`, `String.isBlank`, `String.strip`, `String.repeat`, `Stream.toList()`, `java.time`, `java.util.Base64` ni `Objects.requireNonNullElse`. Usa `Collections.unmodifiableList(new ArrayList<>(…))`, `Arrays.asList`, `trim().isEmpty()`.
9. **Hilos:** nada de base de datos ni archivos en el hilo principal; `Callback` se entrega en el ejecutor `main`. Sin `Thread.sleep` ni `allowMainThreadQueries` fuera de las pruebas.
10. **Diseño:** tokens del tema (`?attr/colorPrimary`, `@dimen/…`, `@style/TextAppearance.Boticaria.…`). Ningún color en hexadecimal fuera de `res/values*/colors.xml` y de las ilustraciones `img_*`, `ic_logo` e `ic_launcher_*`; nada de `Color.parseColor`.
11. **Textos:** ningún texto visible escrito en el layout ni en Java. Van en `res/values/strings_<área>.xml` (inglés) y `res/values-es/strings_<área>.xml` (español) con las mismas claves. En los layouts, `tools:text` sí se permite para la vista previa.
12. **Íconos:** vectores `ic_*`; nunca emojis (💳 ⭐ 🏷️ 📎 🛵 ✅ ❌ ✓ ☁ 📱) como íconos ni dentro de textos.
13. **Accesibilidad:** áreas táctiles de 48 dp o más; `contentDescription` en íconos que informan o accionan; `android:importantForAccessibility="no"` en los decorativos.
14. **Idioma:** identificadores en inglés; comentarios, mensajes de commit y documentación en español.

### Alcance prohibido

- Red de cualquier tipo: permiso `INTERNET`, Firebase, Retrofit, OkHttp, analítica, anuncios.
- Permisos peligrosos (`READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`, `CAMERA`, `CALL_PHONE`…).
- Pedir o guardar datos de tarjetas.
- Marcas comerciales, laboratorios o cadenas de droguerías reales; nombres, correos, teléfonos o fotos de personas reales.
- Consejos médicos o dosis: las descripciones son neutras y remiten al empaque.

## 4. Archivos que nadie toca sin permiso del jefe

`AGENTS.md`, `docs/`, `.github/`, `tool/`, `build.gradle.kts`,
`settings.gradle.kts`, `gradle/`, `gradle.properties`, `app/proguard-rules.pro`
y `app/schemas/`, salvo que el brief los nombre en "Archivos permitidos".

## 5. Lista de revisión de cada PR (jefe)

1. **[Aislamiento]** Solo cambió los archivos permitidos.
2. **[Integridad]** Sin `TODO`, simulaciones en producción ni errores silenciados.
3. **[Análisis]** `tool/verificar.sh` y `./gradlew lintDebug` sin fallas nuevas.
4. **[Pruebas]** `./gradlew testDebugUnitTest` en verde, con número de pruebas.
5. **[Criterios]** Cada criterio de aceptación del brief se puede señalar en el diff.
6. **[Celular]** El PR dice qué debe probar el humano en la APK.
