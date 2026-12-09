# MAPA DEL PROYECTO MATES

## Estructura de directorios

```
mates/
├── index.html                    # Entrypoint HTML
├── package.json                  # Dependencias y scripts Node
├── svelte.config.js              # Config Svelte (vitePreprocess)
├── tsconfig.json                 # TypeScript strict config
├── vite.config.js                # Vite + Tauri (puerto 1420)
├── pnpm-lock.yaml
├── .env / .env.example           # Variables de entorno (gitignored)
├── AGENTS.md                     # Instrucciones para la IA
├── CONTEXT.md                    # Especificación completa del proyecto
├── MAP.md                        # ← Este archivo
├── README.md                     # Documentación del proyecto
├── CLAUDE.md                     # Instrucciones Claude legacy
├── AIRTABLE_TABLAS.md            # Documentación tablas Airtable
├── .editorconfig                 # Configuración editor
├── .gitignore                    # Ignorados git
│
├── src/                          # ← FRONTEND (Svelte 5 + TS)
│   ├── main.ts                   # Entrypoint: mount App
│   ├── App.svelte                # Componente raíz (199 líneas)
│   ├── app.css                   # Estilos globales
│   ├── prototypes.ts             # Extensiones prototype (Number, String)
│   │
│   ├── ChildSelectView.svelte    # Selección de perfil infantil
│   ├── ChildSessionView.svelte   # Sesión de práctica (preguntas)
│   ├── ChildSummaryView.svelte   # Resumen post-sesión
│   ├── ChildChatView.svelte      # Chat infantil con el profesor
│   ├── SetupPinView.svelte       # Configuración inicial del PIN
│   ├── AdultUnlockView.svelte    # Desbloqueo de zona adulta
│   │
│   ├── lib/
│   │   ├── types.ts              # Tipos/interfaces compartidos
│   │   ├── helpers.ts            # Funciones helper
│   │   └── app-state.svelte.ts   # Estado global (clase AppState)
│   │
│   ├── panels/
│   │   ├── AdultPanelView.svelte       # Contenedor zona adulta (tabs)
│   │   ├── ProfilesTab.svelte          # CRUD perfiles
│   │   ├── LlmTab.svelte               # Config LLM
│   │   ├── SessionsTab.svelte          # Historial de sesiones
│   │   ├── CloudTab.svelte             # Nube / Baserow
│   │   ├── ParentalTab.svelte          # Control parental (solo Android)
│   │   │
│   │   ├── dashboard/
│   │   │   ├── DashboardTab.svelte      # Layout dashboard
│   │   │   ├── ProfileSelector.svelte   # Selector de perfil
│   │   │   ├── StatsGrid.svelte         # Estadísticas globales
│   │   │   ├── ConceptStatus.svelte     # Estado de conceptos
│   │   │   ├── ConceptDetail.svelte     # Detalle por concepto
│   │   │   ├── EvolutionChart.svelte    # Gráfico evolución
│   │   │   ├── RecentSessions.svelte    # Sesiones recientes
│   │   │   └── ExportButtons.svelte     # Export CSV/JSON
│   │   │
│   │   └── professional/
│   │       ├── ProfessionalTab.svelte         # Contenedor profesional
│   │       ├── ProfessionalDashboardTab.svelte# Resumen tutor
│   │       ├── ProfessionalStudentsTab.svelte # Estudiantes asignados
│   │       ├── ProfessionalGroupsTab.svelte   # Grupos
│   │       ├── ProfessionalAssignmentsTab.svelte # Tareas
│   │       └── ProfessionalReportsTab.svelte  # Reportes
│   │
│   └── routes/ (vacío)
│
├── src-tauri/                    # ← BACKEND (Rust + SQLite)
│   ├── Cargo.toml                # Dependencias Rust (rusqlite bundled, argon2, reqwest)
│   ├── tauri.conf.json           # Configuración Tauri v2
│   ├── build.rs                  # Build script (Tauri)
│   ├── capabilities/             # Permisos Tauri
│   ├── icons/                    # Iconos de la app
│   ├── gen/                      # Código generado (Android)
│   │   └── android/app/
│   │       ├── proguard-rules.pro
│   │       └── src/main/
│   │           ├── AndroidManifest.xml
│   │           ├── java/es/benjamin/mates/
│   │           │   ├── MainActivity.kt
│   │           │   ├── ParentalBlockService.kt
│   │           │   └── ParentalBridge.kt
│   │           └── res/
│   │               ├── layout/overlay_bloqueo.xml
│   │               ├── xml/accessibility_service_config.xml
│   │               ├── drawable/ic_parental_sad.xml
│   │               └── values/strings.xml
│   └── src/
│       ├── main.rs               # Entrypoint → llama a mates_lib::run()
│       ├── lib.rs                # Estado AppState + comandos Tauri + setup
│       ├── helpers.rs            # Funciones helper DB, validación, evaluación
│       ├── models.rs             # Structs, enums, constantes, traits
│       ├── parental_android.rs   # Puente JNI del control parental Android
│       ├── email.rs              # Cliente Brevo (email transaccional)
│       │
│       ├── cloud/
│       │   ├── mod.rs            # CloudSession, CloudStatus
│       │   ├── baserow.rs        # Cliente HTTP Baserow
│       │   ├── commands.rs       # Comandos cloud (registro, login, sync, etc.)
│       │   └── sync.rs           # Sincronización bidireccional SQLite ↔ Baserow
│       │
│       └── llm/
│           ├── mod.rs            # LLMQuestion, LLMExplanation, LLMProviderEnum
│           ├── common.rs         # Prompts, parsing, chat_request, logs
│           ├── commands.rs       # build_provider(), load_llm_config()
│           ├── ollama.rs         # Proveedor Ollama
│           ├── gemini.rs         # Proveedor Google Gemini
│           └── openai_compatible.rs # Proveedor OpenAI-compatible
│
├── docs/
│   └── doc-API-Baserow.md        # Documentación API Baserow
│
├── scripts/
│   └── bump-version.mjs          # Script para incrementar versión
│
├── specs/                        # Especificaciones OpenSpec
│   ├── CLOUD.md                  # Especificación cloud (Baserow)
│   └── PARENTAL.md               # Especificación control parental Android
├── agents_docs/
│   └── baserow-api.md            # Documentación técnica Baserow
├── static/                       # Assets estáticos
│   ├── favicon.png               # Favicon
│   ├── svelte.svg                # Logo Svelte
│   ├── tauri.svg                 # Logo Tauri
│   └── vite.svg                  # Logo Vite
└── .github/workflows/            # CI/CD
    └── build-desktop.yml         # Build Linux, macOS, Windows y Android
```

---

## FRONTEND — `src/`

### `src/main.ts` (10 líneas)
| Símbolo | Tipo | Línea | Descripción |
|---------|------|-------|-------------|
| `app` | `const` | 6 | Mount de App Svelte en `#app` |

### `src/prototypes.ts` (87 líneas)
| Símbolo | Tipo | Línea | Descripción |
|---------|------|-------|-------------|
| `String.prototype.getIdNumber` | declaración | 3 | Declaración de tipo (sin implementación en este archivo) |
| `String.prototype.toInt` | método | 22 | Convierte string a entero |
| `String.prototype.toFloat<T>` | método | 55 | Convierte string a float con control de decimales |
| `Number.prototype.toInt` | método | 22 | Convierte número a entero |
| `Number.prototype.toFloat<T>` | método | 55 | Formatea número con decimales |
| `Number.DECIMAL_SEP` | prop | 85 | Separador decimal: `','` |
| `Number.GROUP_SEP` | prop | 86 | Separador miles: `'.'` |
| `Number.LOCALE` | prop | 87 | Locale por defecto: `'es-ES'` |
| `roundToPrecision` | función | 25 | Redondeo con aritmética de enteros (evita drift flotante) |

### `src/app.css` (241 líneas)
Estilos globales: botones, formularios, layout, perfil, sesión, dashboard, profesional, spinner, responsive.

### `src/App.svelte` (199 líneas)
| Símbolo | Tipo | Línea | Descripción |
|---------|------|-------|-------------|
| `onMount` | hook | 27 | Inicializa status, auto-login cloud con await sync si email verificado, purga sesiones antiguas |
| `onMount` (foco) | hook | 47 | Recarga el estado parental al volver a la app en Android |
| Indicador nube | SVG | 68 | Icono nube + punto verde/rojo/gris en barra superior |
| Vista `"loading"` | bloque | 90 | Pantalla de carga |
| Vista `"setup_pin"` | bloque | 93 | SetupPinView |
| Vista `"child_select"` | bloque | 96 | ChildSelectView |
| Vista `"child_session"` | bloque | 109 | ChildSessionView |
| Vista `"child_session"` (cargando) | bloque | 127 | Spinner de generación de pregunta |
| Vista `"child_summary"` | bloque | 133 | ChildSummaryView |
| Vista `"child_chat"` | bloque | 140 | ChildChatView |
| Vista `"adult_unlock"` | bloque | 149 | AdultUnlockView |
| Vista `"adult_panel"` | bloque | 155 | AdultPanelView |

### `src/ChildSelectView.svelte` (267 líneas)
| Prop | Tipo | Descripción |
|------|------|-------------|
| `profiles` | `Profile[]` | Lista de perfiles |
| `selectedProfileId` | `string` | Perfil seleccionado |
| `selectedSubject` | `Subject` | Asignatura elegida |
| `parentalStatus` | `ParentalStatus \| null` | Estado del control parental (banner de tiempo) |
| `onSelectProfile` | callback | Selecciona un perfil |
| `onSelectSubject` | callback | Elige asignatura |
| `onStartChat` | callback | Abre el chat |
| `onStartSession` | callback | Inicia sesión de práctica |
| `courseLabel` | función | Formatea curso |

### `src/ChildSessionView.svelte` (182 líneas)
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `handleSubmit` | 46 | Envía respuesta |
| `handleKeydown` | 53 | Ctrl+Enter para enviar |
| `$effect` | 60 | Auto-focus en textarea al cambiar pregunta |
| Cabecera parental | 70 | Muestra tiempo restante o "Tiempo agotado" |
| Aviso de tiempo agotado | 77 | Invita a la sesión de 10 preguntas |

### `src/ChildSummaryView.svelte` (122 líneas)
| Prop | Descripción |
|------|-------------|
| `sessionSummary` | Resumen de sesión (incluye `bonus_minutes`) |
| `childName` | Nombre del niño |
| `onGoHome` | Volver a inicio |

### `src/ChildChatView.svelte` (238 líneas)
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `handleKeydown` | 37 | Envía con Enter |
| `$effect` | 45 | Auto-scroll y efecto de escritura |

### `src/SetupPinView.svelte` (29 líneas)
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `handleSubmit` | 11 | Envía PIN al configurar |

### `src/AdultUnlockView.svelte` (35 líneas)
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `handleSubmit` | 14 | Verifica PIN |
| `$effect` | 20 | Auto-focus en input PIN |

---

### `src/lib/types.ts` (261 líneas) — Todos los tipos:
| Tipo | Línea | Descripción |
|------|-------|-------------|
| `LevelMode` | 1 | `"automatic" \| "manual"` |
| `Subject` | 2 | `"mates" \| "lengua_espanola" \| "lengua_inglesa" \| "naturales" \| "personalizado"` |
| `AppView` | 3 | `"loading" \| "setup_pin" \| "child_select" \| "child_session" \| "child_summary" \| "child_chat" \| "adult_unlock" \| "adult_panel"` |
| `Profile` | 5 | Perfil de estudiante |
| `SubjectPrompts` | 17 | Prompts por asignatura |
| `LLMConfig` | 19 | Configuración proveedor LLM |
| `AppStatus` | 26 | Estado completo de la app |
| `CurrentQuestion` | 34 | Pregunta activa en sesión |
| `StartSessionResponse` | 43 | Respuesta al iniciar sesión |
| `SubmitAnswerResponse` | 49 | Resultado de evaluar respuesta |
| `ExplanationResponse` | 58 | Explicación generada |
| `SessionQuestion` | 65 | Pregunta de sesión |
| `Session` | 81 | Sesión de práctica |
| `SessionSummary` | 94 | Resumen de sesión |
| `DashboardStats` | 107 | Estadísticas dashboard |
| `ConceptStat` | 119 | Estadística por concepto |
| `EvolutionPoint` | 127 | Punto de evolución |
| `ExportSessionRow` | 135 | Fila exportación CSV/JSON |
| `User` | 149 | Usuario profesional |
| `StudentGroup` | 156 | Grupo de estudiantes |
| `TutorStudentInfo` | 163 | Info estudiante para tutor |
| `TutorDashboard` | 172 | Panel de control tutor |
| `Assignment` | 179 | Tarea asignada |
| `Report` | 190 | Reporte generado |
| `ProfileForm` | 199 | Formulario de perfil |
| `CloudStatus` | 210 | Estado conexión nube |
| `SyncResult` | 219 | Resultado sincronización |
| `ParentalConfig` | 227 | Configuración del control parental |
| `ParentalStatus` | 233 | Estado diario del control parental |
| `ParentalPermissions` | 243 | Permisos Android del control parental |

### `src/lib/helpers.ts` (46 líneas)
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `emptyPrompts()` | 4 | Crea prompts vacíos por asignatura |
| `subjectLabel(s)` | 9 | Etiqueta legible de la asignatura |
| `emptyProfileForm()` | 18 | Crea ProfileForm vacío |
| `courseLabel(c)` | 26 | `3 → "3o Primaria"` |
| `courseForAge(a)` | 32 | Edad → curso recomendado |
| `formatTime(secs)` | 38 | `125 → "2m 5s"` |
| `msg(e)` | 46 | Error desconocido → string |

### `src/lib/app-state.svelte.ts` (1103 líneas) — Clase `AppState`
#### Estado reactivo
| Prop | Línea | Descripción |
|------|-------|-------------|
| `view` | 15 | Vista actual |
| `status` | 16 | Estado App desde backend |
| `error` / `notice` | 17-18 | Mensajes UI |
| `pendingServerRequests` | 19 | Contador spinner |
| `isWaitingForServer` | 20 | Deriva si hay requests pendientes |
| `selectedProfileId` | 23 | Perfil seleccionado |
| `selectedSubject` | 24 | Asignatura seleccionada |
| `sessionId` | 25 | Sesión activa |
| `currentQuestion` | 26 | Pregunta actual |
| `studentAnswer` | 27 | Respuesta del alumno |
| `answerFeedback` | 28 | Feedback tras responder |
| `showExplanation` / `explanationData` | 29-30 | Estado explicación |
| `isLoadingExplanation` | 31 | Flag cargando explicación |
| `sessionSummary` | 32 | Resumen post-sesión |
| `questionStartTime` | 33 | Timestamp inicio pregunta |
| `isSubmitting` | 34 | Flag enviando respuesta |
| `adultTab` | 37 | Tab activo zona adulta (incluye `parental`) |
| `loginPin` | 38 | PIN de login |
| `promptSubject` | 39 | Asignatura del editor de prompts |
| `profileForm` | 40 | Formulario perfil |
| `llmForm` | 43 | Formulario LLM |
| `testResult` | 46 | Resultado test conexión |
| `llmModels` / `llmModelsError` | 47-48 | Modelos disponibles del proveedor |
| `resetPhrase` / `showReset` | 49-50 | Frase confirmación RESET |
| `sessionHistory` | 51 | Historial sesiones |
| `historyProfileId` | 52 | Perfil seleccionado en historial |
| `detailSessionSummary` | 53 | Resumen detallado de sesión para el modal |
| `deletedProfiles` | 56 | Perfiles eliminados (soft-delete) |
| `deletedSessions` | 59 | Sesiones eliminadas (soft-delete) |
| `parentalConfig` | 63 | Configuración parental |
| `parentalStatus` | 64 | Estado parental del día |
| `parentalPermissions` | 65 | Permisos Android |
| `parentalForm` | 66 | Formulario parental |
| `parentalLoadSeq` | 68 | Invalida cargas parentales antiguas |
| `dashboardProfileId` | 71 | Perfil seleccionado en dashboard |
| `dashboardStats` / `conceptStats` / `evolutionData` | 72-74 | Datos dashboard |
| `conceptFilter` / `filteredConceptStats` | 75-79 | Filtro por concepto |
| `recentSessions` / `recentLimit` | 81-82 | Sesiones recientes |
| `currentUser` / `users` / `tutorStudents` etc. | 85-95 | Estado profesional |
| `professionalTab` | 92 | Pestaña activa profesional |
| `groupForm` / `assignmentForm` / `reportForm` | 93-95 | Formularios profesional |
| `cloudStatus` | 98 | Estado nube |
| `cloudForm` | 99 | Formulario nube |
| `chatMessages` / `isChatLoading` / `chatTypewriterText` | 109-111 | Estado del chat |

#### Métodos principales
| Método | Línea | Descripción |
|--------|-------|-------------|
| `withServerWait()` | 127 | Ejecuta acción con spinner |
| `run()` | 144 | Wrapper con manejo de errores |
| `refreshStatus()` | 161 | Recarga estado completo backend |
| `setupPin()` | 185 | Configura PIN guardián |
| `unlockAdult()` | 199 | Verifica PIN y desbloquea |
| `lockAdult()` | 214 | Bloquea zona adulta y refresca estado parental |
| `resetData()` | 229 | Borra todos los datos (confirma RESET) |
| `saveProfile()` | 244 | Crea o actualiza perfil |
| `editProfile()` | 278 | Carga perfil en formulario |
| `deleteProfile()` | 298 | Elimina perfil |
| `loadDeletedProfiles()` | 317 | Carga perfiles eliminados |
| `recoverProfile()` | 330 | Recupera perfil eliminado |
| `deleteSession()` | 350 | Elimina sesión individual (soft-delete, sin spinner global) |
| `recoverSession()` | 376 | Recupera sesión eliminada |
| `purgeOldSessions()` | 401 | Purga sesiones eliminadas > 30 días (silencioso, al arranque) |
| `saveLLMConfig()` | 414 | Guarda config LLM |
| `testLLM()` | 432 | Prueba conexión LLM |
| `loadLLMModels()` | 449 | Carga modelos del proveedor |
| `loadSessions()` | 465 | Carga historial sesiones |
| `loadDeletedSessions()` | 475 | Carga sesiones eliminadas |
| `loadSessionDetail()` | 488 | Carga resumen detallado de una sesión |
| `closeSessionDetail()` | 497 | Limpia el detalle de sesión |
| `loadParental()` | 505 | Carga config, estado y permisos parentales |
| `loadParentalStatus()` | 538 | Recarga solo el estado parental |
| `loadParentalPermissions()` | 549 | Recarga solo los permisos Android |
| `validParentalLimit()` | 560 | Sanea el límite antes de guardar |
| `saveParentalConfig()` | 570 | Guarda control y límite, recarga y sincroniza |
| `resetParentalTime()` | 600 | Reinicia consumo y bonus del día |
| `openParentalSettings()` | 621 | Abre un ajuste Android |
| `loadDashboard()` | 634 | Carga stats dashboard |
| `exportData()` | 650 | Exporta CSV/JSON |
| `loadProfessionalData()` | 695 | Carga datos profesionales |
| `createGroup()` | 710 | Crea grupo |
| `createAssignment()` | 725 | Crea tarea |
| `generateReportAction()` | 748 | Genera reporte |
| `assignStudentToMe()` | 766 | Asigna estudiante a tutor |
| `removeStudentFromMe()` | 779 | Remueve asignación |
| `loadCloudStatus()` | 792 | Carga estado nube |
| `registerCloudAccount()` | 807 | Registro en Baserow |
| `loginCloudAccount()` | 831 | Login en Baserow |
| `logoutCloudAccount()` | 859 | Logout nube |
| `syncNow()` | 870 | Sincronización manual |
| `forceSyncFromCloud()` | 886 | Fuerza descarga desde la nube |
| `setAutoLogin()` | 902 | Activa/desactiva auto-login |
| `verifyEmailCode()` | 911 | Verifica código email |
| `resendVerificationCode()` | 922 | Reenvía código de verificación |
| `deleteCloudAccount()` | 933 | Elimina cuenta de nube |
| `changeCloudEmail()` | 946 | Cambia email de la cuenta |
| `selectProfile()` | 957 | Selecciona perfil infantil |
| `startSession()` | 968 | Inicia sesión práctica |
| `submitAnswer()` | 993 | Envía respuesta |
| `loadExplanation()` | 1020 | Carga explicación LLM |
| `nextQuestion()` | 1037 | Avanza a siguiente pregunta |
| `goHome()` | 1049 | Vuelve a child_select |
| `startChat()` | 1058 | Inicia chat infantil |
| `sendChatMessage()` | 1070 | Envía mensaje al chat |

---

### `src/panels/AdultPanelView.svelte` (46 líneas)
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| Tabs: perfiles, LLM, historial, dashboard, nube, profesional | 20-25 | Navegación de tabs |
| Tab "Control parental" | 27 | Solo si `appState.isAndroid` |
| Render de `ParentalTab` | 43 | Solo Android |

### `src/panels/ParentalTab.svelte` (366 líneas)
Panel de control parental. Incluye:
- Asistente de permisos Android (ajustes restringidos, accesibilidad, overlay y acceso de uso) con refresco cada 2 s y al recuperar foco.
- Toggle de activación y campo de límite diario (5-1440 min) con presets 30/45/60.
- Botón Guardar (aplica toggle y límite) y botón Reiniciar tiempo de hoy (consumo y bonus).
- Tarjeta de estado: restante, consumido, bonus, límite y estado desactivado/activo/agotado.

### `src/panels/ProfilesTab.svelte` (67 líneas)
CRUD perfiles + reset datos.

### `src/panels/LlmTab.svelte` (81 líneas)
Formulario configuración LLM + selector de modelos + test conexión.

### `src/panels/SessionsTab.svelte` (236 líneas)
Selector perfil + listado historial sesiones + botón eliminar por sesión (soft-delete con confirmación y spinner inline) + modal detalle de sesión.

### `src/panels/CloudTab.svelte` (289 líneas)
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `toggleMode()` | 7 | Alterna login/registro |

### `src/panels/dashboard/DashboardTab.svelte` (21 líneas)
Layout: ProfileSelector, StatsGrid, ConceptStatus, ConceptDetail, EvolutionChart, RecentSessions, ExportButtons.

### `src/panels/dashboard/StatsGrid.svelte` (42 líneas)
Muestra 8 tarjetas de estadísticas globales.

### `src/panels/dashboard/ConceptStatus.svelte` (33 líneas)
Conceptos dominados, en progreso, necesitan práctica.

### `src/panels/dashboard/ConceptDetail.svelte` (24 líneas)
Barras de precisión por concepto + filtro.

### `src/panels/dashboard/EvolutionChart.svelte` (17 líneas)
Gráfico de evolución por sesión.

### `src/panels/dashboard/RecentSessions.svelte` (22 líneas)
Lista sesiones recientes con barras de precisión.

### `src/panels/dashboard/ExportButtons.svelte` (8 líneas)
Botones exportar CSV y JSON.

### `src/panels/dashboard/ProfileSelector.svelte` (13 líneas)
Selector de perfil para dashboard.

### `src/panels/professional/ProfessionalTab.svelte` (34 líneas)
Contenedor con subtabs: Resumen, Estudiantes, Grupos, Tareas, Reportes.

### `src/panels/professional/ProfessionalDashboardTab.svelte` (41 líneas)
Stats tutor (estudiantes, tareas activas, reportes) + lista estudiantes.

### `src/panels/professional/ProfessionalStudentsTab.svelte` (36 líneas)
Estudiantes asignados + asignar nuevo.

### `src/panels/professional/ProfessionalGroupsTab.svelte` (25 líneas)
Crear grupo + listar grupos.

### `src/panels/professional/ProfessionalAssignmentsTab.svelte` (41 líneas)
Crear tarea + listar tareas activas.

### `src/panels/professional/ProfessionalReportsTab.svelte` (31 líneas)
Generar reporte + listar reportes.

---

## BACKEND — `src-tauri/src/`

### `src-tauri/src/main.rs` (6 líneas)
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `main()` | 4 | Llama a `mates_lib::run()` |

### `src-tauri/src/lib.rs` (2107 líneas)

#### Struct `AppState` (línea 30)
Campos: `db` (Mutex\<Connection\>), `adult_unlocked`, `llm_provider`, `llm_config`, `locale`, `baserow_client`, `cloud_session`, `email_client`.

#### Comandos Tauri registrados (handler al final, línea 2032)

##### lib.rs (55 comandos)
| Comando | Línea | Descripción |
|---------|-------|-------------|
| `get_app_status` | 50 | Estado general de la app |
| `setup_guardian_pin` | 101 | Configura PIN (hash Argon2) |
| `verify_guardian_pin` | 122 | Verifica PIN |
| `lock_adult_area` | 139 | Bloquea zona adulta |
| `set_locale` | 150 | Establece locale (es-ES) |
| `reset_local_data` | 161 | Borra todos los datos locales |
| `list_profiles` | 183 | Lista perfiles |
| `get_profile_prompts` | 197 | Lee prompts por asignatura de un perfil |
| `create_profile` | 211 | Crea perfil |
| `update_profile` | 238 | Actualiza perfil |
| `delete_profile` | 262 | Elimina perfil |
| `recover_profile` | 288 | Recupera perfil eliminado |
| `delete_session` | 314 | Elimina sesión individual (soft-delete) |
| `recover_session` | 336 | Recupera sesión eliminada |
| `purge_old_sessions` | 354 | Purga sesiones eliminadas > 30 días |
| `list_deleted_profiles` | 383 | Lista perfiles eliminados |
| `get_llm_config` | 399 | Lee config LLM |
| `set_llm_config` | 413 | Guarda config LLM |
| `test_llm_connection` | 445 | Prueba conexión LLM |
| `list_llm_models` | 471 | Lista modelos del proveedor |
| `chat_message` | 496 | Chat con el profesor |
| `start_session` | 551 | Inicia sesión (10 preguntas) |
| `generate_question` | 583 | Genera pregunta con LLM |
| `submit_answer` | 609 | Evalúa respuesta |
| `get_explanation` | 694 | Explicación + reformulación |
| `end_session` | 767 | Finaliza sesión y genera resumen |
| `get_dashboard_stats` | 850 | Estadísticas dashboard |
| `get_concept_stats` | 929 | Stats por concepto |
| `get_evolution` | 943 | Evolución temporal |
| `export_sessions` | 982 | Exporta sesiones (CSV) |
| `get_session_summary` | 1027 | Obtiene resumen de sesión sin modificar estado |
| `list_sessions` | 1093 | Lista sesiones de perfil |
| `list_deleted_sessions` | 1130 | Lista sesiones eliminadas |
| `create_user` | 1171 | Crea usuario profesional |
| `login_user` | 1199 | Login usuario profesional |
| `list_users` | 1229 | Lista usuarios |
| `create_student_group` | 1261 | Crea grupo |
| `list_student_groups` | 1283 | Lista grupos |
| `add_student_to_group` | 1312 | Agrega estudiante a grupo |
| `remove_student_from_group` | 1328 | Remueve estudiante de grupo |
| `list_group_students` | 1346 | Lista estudiantes de grupo |
| `assign_student_to_tutor` | 1390 | Asigna estudiante a tutor |
| `remove_student_from_tutor` | 1409 | Remueve asignación |
| `list_tutor_students` | 1427 | Lista estudiantes del tutor |
| `create_assignment` | 1471 | Crea tarea |
| `list_assignments` | 1502 | Lista tareas |
| `generate_report` | 1540 | Genera reporte |
| `list_reports` | 1577 | Lista reportes |
| `get_tutor_dashboard` | 1612 | Panel de control tutor |
| `get_parental_config` | 1689 | Lee config parental (zona adulta) |
| `set_parental_config` | 1707 | Guarda config parental (zona adulta) |
| `get_parental_status` | 1740 | Estado parental del día |
| `reset_parental_time` | 1753 | Reinicia consumo y bonus (zona adulta) |
| `get_parental_permissions` | 1769 | Estado de permisos Android |
| `open_parental_settings` | 1791 | Abre un ajuste Android |

##### cloud/commands.rs (11 comandos)
| Comando | Línea | Descripción |
|---------|-------|-------------|
| `register_account` | 70 | Registro en Baserow + email verificación |
| `login_account` | 213 | Login con email + password |
| `logout_account` | 299 | Cierra sesión |
| `sync_all_data` | 333 | Sincroniza todos los datos |
| `force_sync_from_cloud` | 373 | Fuerza sobrescritura local con datos remotos |
| `get_cloud_status` | 424 | Estado conexión |
| `set_cloud_auto_login` | 465 | Activa/desactiva auto-login |
| `verify_email_code` | 489 | Verifica código email |
| `resend_verification_code` | 545 | Reenvía código verificación |
| `delete_cloud_account` | 605 | Elimina cuenta de nube |
| `change_cloud_email` | 664 | Cambia email de la cuenta |

##### email.rs (5 comandos)
| Comando | Línea | Descripción |
|---------|-------|-------------|
| `send_transac_email` | 373 | Envía email transaccional |
| `list_transac_emails` | 387 | Lista emails enviados |
| `get_email_content` | 401 | Obtiene contenido de email |
| `get_email_status` | 415 | Estado de un email |
| `delete_scheduled_email` | 430 | Elimina email programado |

#### Funciones helper internas
| Función | Línea | Descripción |
|---------|-------|-------------|
| `generate_question_for_session()` | 1817 | Genera pregunta LLM y guarda en DB |
| Tests | 1898 | Tests unitarios de `evaluate_answer_local` |
| `run()` | 1967 | Punto de entrada Tauri (setup DB, LLM, cloud, handlers) |

### `src-tauri/src/models.rs` (569 líneas)

#### Constantes
| Constante | Línea | Descripción |
|-----------|-------|-------------|
| `PIN_SETTING_KEY` | 7 | `"guardian_pin_hash"` |
| `DEFAULT_LLM_MODEL` | 9 | `"qwen2.5-math"` |
| `LLM_PROVIDER_KEY` | 11 | `"llm_provider"` |
| `LLM_MODEL_KEY` | 13 | `"llm_model"` |
| `LLM_BASE_URL_KEY` | 15 | `"llm_base_url"` |
| `LLM_API_KEY_KEY` | 17 | `"llm_api_key"` |
| `CLOUD_SESSION_KEY` | 19 | `"cloud_session_user_id"` |
| `CLOUD_LAST_SYNC_KEY` | 21 | `"cloud_last_sync"` |
| `CLOUD_AUTO_LOGIN_KEY` | 23 | `"cloud_auto_login"` |
| `CLOUD_USER_NAME_KEY` | 25 | `"cloud_session_user_name"` |
| `CLOUD_EMAIL_KEY` | 27 | `"cloud_session_email"` |
| `CLOUD_VERIFICATION_CODE_KEY` | 29 | `"cloud_verification_code"` |
| `CLOUD_EMAIL_VERIFIED_KEY` | 31 | `"cloud_email_verified"` |
| `PARENTAL_ENABLED_KEY` | 33 | `"parental_enabled"` |
| `PARENTAL_LIMIT_KEY` | 35 | `"parental_daily_limit_minutes"` |
| `PARENTAL_DATE_KEY` | 37 | `"parental_state_date"` |
| `PARENTAL_USED_KEY` | 39 | `"parental_state_used_seconds"` |
| `PARENTAL_BONUS_KEY` | 41 | `"parental_state_bonus_seconds"` |
| `PARENTAL_DEFAULT_LIMIT_MINUTES` | 43 | 60 |

#### Structs principales
| Struct | Línea | Descripción |
|--------|-------|-------------|
| `LLMConfig` | 47 | Configuración proveedor LLM |
| `AppStatus` | 68 | Estado app (PIN, perfiles, LLM, cloud) |
| `Profile` | 78 | Perfil estudiante |
| `CreateProfileRequest` | 92 | Crear perfil (input) |
| `UpdateProfileRequest` | 106 | Actualizar perfil (input) |
| `Session` | 190 | Sesión de práctica |
| `SessionQuestion` | 205 | Pregunta de sesión |
| `SessionSummary` | 225 | Resumen sesión completada |
| `StartSessionResponse` | 242 | Respuesta inicio sesión |
| `CurrentQuestion` | 250 | Pregunta actual |
| `SubmitAnswerRequest` | 261 | Envío respuesta (input) |
| `SubmitAnswerResponse` | 270 | Resultado evaluación |
| `ExplanationResponse` | 281 | Explicación generada |
| `GetQuestionRequest` | 290 | Petición de pregunta |
| `DashboardStats` | 299 | Estadísticas dashboard |
| `ConceptStat` | 314 | Estadística por concepto |
| `EvolutionPoint` | 325 | Punto evolución |
| `ExportSessionRow` | 336 | Fila exportación |
| `User` | 352 | Usuario profesional |
| `CreateUserRequest` | 361 | Crear usuario (input) |
| `LoginRequest` | 369 | Login profesional (input) |
| `StudentGroup` | 375 | Grupo estudiantes |
| `CreateStudentGroupRequest` | 384 | Crear grupo (input) |
| `TutorStudent` | 390 | Relación tutor-estudiante |
| `AssignStudentRequest` | 399 | Asignar estudiante (input) |
| `Assignment` | 405 | Tarea asignada |
| `CreateAssignmentRequest` | 418 | Crear tarea (input) |
| `Report` | 427 | Reporte generado |
| `GenerateReportRequest` | 438 | Generar reporte (input) |
| `TutorDashboard` | 445 | Panel tutor |
| `TutorStudentInfo` | 454 | Info estudiante (tutor) |
| `LLMConfigRequest` | 465 | Config LLM (input) |
| `RegisterRequest` | 490 | Registro cloud (input) |
| `CloudLoginRequest` | 504 | Login cloud (input) |
| `ChatMessageRequest` | 517 | Chat (input) |
| `ChatMessageResponse` | 530 | Chat (output) |
| `ParentalConfig` | 536 | Configuración parental |
| `SetParentalConfigRequest` | 544 | Guardar config parental (input) |
| `ParentalStatus` | 551 | Estado parental diario |
| `ParentalPermissions` | 563 | Permisos Android |

#### Enums y Traits
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `Subject` | 122 | Mates / LenguaEspanola / LenguaInglesa / Naturales / Personalizado |
| `Subject::as_str()` | 132 | Serializa a string |
| `Subject::from_db()` | 143 | Deserializa desde DB |
| `LevelMode` | 164 | `Automatic / Manual` |
| `LevelMode::as_str()` | 171 | Serializa a string |
| `LevelMode::from_db()` | 179 | Deserializa desde DB |
| `HasAdultUnlocked` | 477 | Trait para acceso a `adult_unlocked` |

### `src-tauri/src/helpers.rs` (1564 líneas)

| Función | Línea | Descripción |
|---------|-------|-------------|
| `setup_database()` | 22 | Crea todas las tablas SQLite |
| `ensure_profile_manual_prompt_column()` | 171 | Migración columna manual_prompt |
| `ensure_sessions_subject_column()` | 200 | Migración columna subject |
| `ensure_soft_delete_columns()` | 218 | Migración columnas deleted_at/updated_at |
| `has_column()` | 248 | Comprueba si una tabla tiene una columna |
| `get_setting()` | 275 | Lee setting de app_settings |
| `set_setting()` | 293 | Guarda/actualiza setting |
| `parental_day()` | 307 | Día parental (local - 6 h) |
| `read_seconds_setting()` | 314 | Lee segundos de una clave |
| `ensure_parental_today()` | 331 | Reset diario perezoso |
| `load_parental_config()` | 359 | Lee configuración parental |
| `load_parental_status()` | 386 | Calcula estado parental del día |
| `add_parental_usage_seconds()` | 418 | Suma consumo si está activo |
| `reset_parental_time_today()` | 437 | Reinicia consumo y bonus |
| `grant_parental_bonus_if_earned()` | 459 | Concede bonus 60/30 min |
| `profile_from_row()` | 505 | Construye Profile desde fila SQL |
| `get_profile_by_id()` | 533 | Busca perfil por ID |
| `list_profiles_from_db()` | 554 | Lista todos los perfiles |
| `list_deleted_profiles_from_db()` | 580 | Lista perfiles eliminados |
| `get_session_by_id()` | 607 | Busca sesión por ID |
| `get_question_by_id()` | 643 | Busca pregunta por ID |
| `list_questions_for_session()` | 681 | Lista preguntas de sesión |
| `require_adult_unlocked()` | 724 | Verifica zona adulta desbloqueada |
| `validate_pin()` | 742 | Valida formato PIN (4-6 dígitos) |
| `hash_pin()` | 759 | Hash Argon2 de PIN |
| `verify_pin()` | 779 | Verifica PIN contra hash |
| `validate_profile_input()` | 799 | Valida campos de perfil |
| `resolve_manual_prompt()` | 846 | Normaliza contexto pedagógico |
| `prompt_for_profile()` | 865 | Obtiene prompt de un perfil y asignatura |
| `load_profile_prompts()` | 885 | Carga prompts por asignatura |
| `save_profile_prompts()` | 911 | Guarda prompts por asignatura |
| `migrate_manual_prompt_to_profile_prompts()` | 947 | Migración de prompt único a prompts |
| `resolve_current_level()` | 997 | Resuelve nivel (auto/manual) |
| `promote_level_if_ready()` | 1022 | Sube de nivel al dominar el nivel |
| `get_weakest_concept()` | 1070 | Concepto con peor rendimiento |
| `get_default_concept_for_year()` | 1099 | Concepto por defecto según curso |
| `get_default_concept_for_subject()` | 1121 | Concepto por asignatura y curso |
| `fold_accent()` | 1140 | Elimina diacríticos de un carácter (conserva `ñ`) |
| `alternative_answers()` | 1160 | Extrae alternativas `A (o B)` de la respuesta correcta |
| `answers_match()` | 1194 | Compara respuesta del alumno con la esperada (texto, sin acentos, numérica) |
| `evaluate_answer_local()` | 1250 | Evaluación local de respuesta (alternativas solo fuera de Lengua) |
| `expected_numeric_result()` | 1297 | Extrae resultado numérico esperado |
| `final_numeric_result()` | 1320 | Último número en respuesta alumno |
| `extract_numbers()` | 1333 | Extrae todos los números de un texto |
| `generate_default_explanation()` | 1375 | Explicación genérica (fallback) |
| `get_concept_stats_for_profile()` | 1393 | Estadísticas por concepto desde DB |
| Tests parentales | 1429 | Tests de bonus, reset y bloqueo |

### `src-tauri/src/parental_android.rs` (259 líneas)
Puente JNI entre Rust y Kotlin para el control parental.

| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `set_db_path()` | 47 | Registra la ruta de SQLite compartida |
| `permissions()` | 56 | Lee accesibilidad, overlay, uso y ajustes restringidos |
| `open_settings()` | 76 | Abre el ajuste Android indicado |
| `hide_overlay()` | 97 | Pide al servicio retirar el overlay |
| `with_db()` | 107 | Conexión SQLite estática del puente |
| `cache_bridge()` | 122 | Cachea JVM y clase `ParentalBridge` |
| `bridge_bool()` | 136 | Invoca un método booleano de Kotlin |
| `package_allowed()` | 146 | Allowlist (Mates, System UI, LibreLink, dialer, IME) |
| `jni_bool()` | 159 | Convierte bool a JNI |
| `nativeSetDbPath` | 164 | Export JNI |
| `nativeIsEnabled` | 177 | Export JNI |
| `nativeIsBlocked` | 189 | Export JNI |
| `nativeAddUsage` | 201 | Export JNI |
| `nativeIsPackageAllowed` | 217 | Export JNI |
| `nativeSetDialerPackage` | 232 | Export JNI |
| `nativeSetImePackage` | 247 | Export JNI |

### `src-tauri/src/email.rs` (441 líneas)

| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `EmailClient` | 12 | Cliente HTTP Brevo |
| `request_error()` | 175 | Formatea errores de red |
| `format_error()` | 183 | Formatea errores HTTP Brevo |
| `SendEmailRequest` | 204 | Request de envío |
| `Sender` | 225 | Remitente |
| `Recipient` | 233 | Destinatario |
| `Attachment` | 240 | Adjunto |
| `MessageVersion` | 248 | Versión de mensaje |
| `EmailListFilters` | 261 | Filtros de listado |
| `StatusFilters` | 276 | Filtros de estado |
| `SendEmailResponse` | 291 | Respuesta de envío |
| `EmailListResponse` | 298 | Respuesta de listado |
| `EmailSummary` | 305 | Resumen de email |
| `EmailContentResponse` | 322 | Contenido de email |
| `EmailEvent` | 338 | Evento de email |
| `BatchStatus` | 360 | Estado de lote |

#### Comandos Tauri (email)
| Comando | Línea |
|---------|-------|
| `send_transac_email` | 373 |
| `list_transac_emails` | 387 |
| `get_email_content` | 401 |
| `get_email_status` | 415 |
| `delete_scheduled_email` | 430 |

---

### `src-tauri/src/cloud/mod.rs` (37 líneas)

| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `CloudSession` | 22 | Sesión activa en la nube |
| `CloudStatus` | 30 | Estado de conexión |

### `src-tauri/src/cloud/baserow.rs` (196 líneas)

| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `retry()` | 8 | Reintento con backoff (3 intentos) |
| `BaserowClient` | 33 | Cliente HTTP Baserow |
| `BaserowClient::new()` | 40 | Constructor |
| `BaserowClient::set_user_id()` | 51 | Fija el user_id de las peticiones |
| `BaserowClient::url()` | 56 | URL de tabla |
| `BaserowClient::url_row()` | 61 | URL de fila |
| `BaserowClient::list_rows()` | 68 | Lista filas (paginado) |
| `BaserowClient::create_row()` | 114 | Crea fila |
| `BaserowClient::update_row()` | 140 | Actualiza fila (PATCH) |
| `BaserowClient::delete_row()` | 166 | Borra fila |
| `BaserowClient::find_account_by_email()` | 192 | Busca cuenta por email |

### `src-tauri/src/cloud/commands.rs` (762 líneas)

| Comando Tauri | Línea | Descripción |
|---------------|-------|-------------|
| `register_account` | 70 | Registro en Baserow + email verificación |
| `login_account` | 213 | Login con email + password |
| `logout_account` | 299 | Cierra sesión |
| `sync_all_data` | 333 | Sincroniza todos los datos |
| `force_sync_from_cloud` | 373 | Fuerza sobrescritura local con datos remotos |
| `get_cloud_status` | 424 | Estado conexión |
| `set_cloud_auto_login` | 465 | Activa/desactiva auto-login |
| `verify_email_code` | 489 | Verifica código email |
| `resend_verification_code` | 545 | Reenvía código verificación |
| `delete_cloud_account` | 605 | Elimina cuenta de nube |
| `change_cloud_email` | 664 | Cambia email de la cuenta |

#### Funciones internas
| Función | Línea | Descripción |
|---------|-------|-------------|
| `generate_verification_code()` | 27 | Código aleatorio 6 dígitos |
| `reload_llm_config()` | 40 | Recarga config LLM tras sync |

### `src-tauri/src/cloud/sync.rs` (2004 líneas)

#### Símbolos y constantes
| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `SyncResult` (pub) | 12 | Resultado sincronización |
| `TABLE_USER_CONFIG` | 33 | ID tabla config (1071740) |
| `SYNCED_SETTING_KEYS` | 38 | 4 claves LLM + 5 parentales |
| `TABLE_USER_PROFILES` | 58 | ID tabla perfiles (1071741) |
| `TABLE_USER_SESSIONS` | 63 | ID tabla sesiones (1071742) |
| `TABLE_USER_SESSION_QUESTIONS` | 68 | ID tabla preguntas (1071743) |
| `is_synced_setting()` | 51 | Filtra claves sincronizables |
| `now_rfc3339()` | 71 | Timestamp UTC RFC3339 |
| `value_to_i64()` | 76 | Extrae i64 de JSON (Number o String) |
| `row_id()` | 81 | Extrae `id` de fila JSON Baserow |
| `row_exists()` | 99 | Comprueba fila padre antes de insertar |

#### Sync normal (upload local → remote, luego download remote → local)
| Función | Línea | Descripción |
|---------|-------|-------------|
| `read_local_app_settings()` | 120 | Lee settings locales |
| `write_remote_config()` | 140 | Escribe config remota en local |
| `upload_local_config()` | 171 | Sube config local a remoto |
| `sync_config_table()` | 221 | Sincroniza tabla config |
| `read_local_profiles()` | 270 | Lee perfiles locales |
| `write_remote_profiles()` | 338 | Escribe perfiles remotos en local |
| `write_profile_prompts()` | 444 | Escribe prompts por asignatura |
| `upload_local_profiles()` | 470 | Sube perfiles locales a remoto |
| `sync_profiles_table()` | 542 | Sincroniza tabla perfiles |
| `read_local_sessions()` | 613 | Lee sesiones locales |
| `upload_local_sessions()` | 661 | Sube sesiones locales a remoto |
| `write_remote_sessions()` | 791 | Escribe sesiones remotas en local |
| `sync_sessions_table()` | 917 | Sincroniza tabla sesiones |
| `read_local_session_questions()` | 999 | Lee preguntas locales |
| `upload_local_session_questions()` | 1053 | Sube preguntas locales a remoto |
| `write_remote_session_questions()` | 1192 | Escribe preguntas remotas en local |
| `sync_session_questions_table()` | 1325 | Sincroniza tabla preguntas |
| `sync_all()` (pub) | 1384 | Sincronización completa (punto entrada) |

#### Sync forzado "Desde la nube" (upload solo locales nuevas, sobrescribe local con remoto)
| Función | Línea | Descripción |
|---------|-------|-------------|
| `upload_new_local_config()` | 1425 | Sube configs locales que no existen en remoto |
| `upload_new_local_profiles()` | 1455 | Sube perfiles locales que no existen en remoto |
| `upload_new_local_sessions()` | 1499 | Sube sesiones locales que no existen en remoto |
| `upload_new_local_session_questions()` | 1543 | Sube preguntas locales que no existen en remoto |
| `force_write_remote_config()` | 1591 | Sobrescribe config local con remota (incondicional) |
| `force_write_remote_profiles()` | 1616 | Sobrescribe perfiles locales con remotos (incondicional) |
| `force_write_remote_sessions()` | 1693 | Sobrescribe sesiones locales con remotas (incondicional) |
| `force_write_remote_session_questions()` | 1770 | Sobrescribe preguntas locales con remotas (incondicional) |
| `force_sync_config_table()` | 1850 | Sincroniza config forzada |
| `force_sync_profiles_table()` | 1881 | Sincroniza perfiles forzada |
| `force_sync_sessions_table()` | 1909 | Sincroniza sesiones forzada |
| `force_sync_session_questions_table()` | 1938 | Sincroniza preguntas forzada |
| `force_sync_all()` (pub) | 1970 | Sincronización forzada completa |

---

### `src-tauri/src/llm/mod.rs` (139 líneas)

| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `LLMQuestion` | 11 | Pregunta generada |
| `LLMExplanation` | 24 | Explicación generada |
| `LLMProviderEnum` | 39 | Enum dispatch: Ollama / Gemini / OpenAICompatible |
| `LLMProviderEnum::generate_question()` | 57 | Genera pregunta (dispatch) |
| `LLMProviderEnum::provide_explanation()` | 77 | Genera explicación (dispatch) |
| `LLMProviderEnum::reformulate_concept()` | 104 | Reformula concepto (dispatch) |
| `LLMProviderEnum::chat_completion()` | 120 | Chat (dispatch) |
| `LLMProviderEnum::list_models()` | 132 | Lista modelos (dispatch) |

### `src-tauri/src/llm/common.rs` (402 líneas)

| Función | Línea | Descripción |
|---------|-------|-------------|
| `locale_to_language()` | 8 | ISO → nombre idioma |
| `subject_language()` | 21 | Idioma según asignatura |
| `subject_exercise_label()` | 30 | Etiqueta de ejercicio |
| `subject_system_prompt()` | 41 | Prompt de sistema por asignatura |
| `subject_explanation_system_prompt()` | 53 | Prompt de explicación |
| `subject_reformulation_system_prompt()` | 65 | Prompt de reformulación |
| `subject_chat_role()` | 77 | Rol del chat |
| `subject_chat_topic()` | 88 | Tema del chat |
| `log_llm_prompt()` | 105 | Loguea prompt en stderr |
| `log_llm_response()` | 124 | Loguea respuesta en stderr |
| `strip_reasoning_content()` | 137 | Elimina `reasoning_content` (DeepSeek) |
| `parse_json_response()` | 266 | Limpia y parsea JSON de respuesta LLM |
| `build_question_prompt()` | 294 | Construye prompt para generar pregunta |
| `parse_question_response()` | 320 | Parsea respuesta → LLMQuestion |
| `build_explanation_prompt()` | 341 | Construye prompt para explicación |
| `parse_explanation_response()` | 360 | Parsea respuesta → LLMExplanation |
| `build_reformulation_prompt()` | 378 | Construye prompt para reformulación |
| `build_manual_context()` | 396 | Contexto pedagógico adicional |

| Struct | Línea | Descripción |
|--------|-------|-------------|
| `ChatMessage` | 113 | Mensaje rol+contenido |

### `src-tauri/src/llm/commands.rs` (68 líneas)

| Función | Línea | Descripción |
|---------|-------|-------------|
| `build_provider()` | 21 | Construye LLMProviderEnum según config |
| `load_llm_config()` | 49 | Carga config desde DB con defaults |

### `src-tauri/src/llm/ollama.rs` (175 líneas)

| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `OllamaChatRequest` | 10 | Request body Ollama |
| `OllamaProvider` | 18 | Proveedor Ollama |
| `OllamaProvider::new()` | 31 | Constructor |
| `OllamaProvider::generate_question()` | 89 | Genera pregunta |
| `OllamaProvider::provide_explanation()` | 106 | Genera explicación |
| `OllamaProvider::reformulate_concept()` | 121 | Reformula concepto |
| `OllamaProvider::chat_completion()` | 133 | Chat |
| `OllamaProvider::list_models()` | 164 | Lista modelos |

### `src-tauri/src/llm/gemini.rs` (197 líneas)

| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `GeminiProvider` | 10 | Proveedor Google Gemini |
| `GeminiProvider::new()` | 23 | Constructor |
| `GeminiProvider::generate_question()` | 85 | Genera pregunta |
| `GeminiProvider::provide_explanation()` | 102 | Genera explicación |
| `GeminiProvider::reformulate_concept()` | 117 | Reformula concepto |
| `GeminiProvider::chat_completion()` | 129 | Chat |
| `GeminiProvider::list_models()` | 172 | Lista modelos |

### `src-tauri/src/llm/openai_compatible.rs` (204 líneas)

| Símbolo | Línea | Descripción |
|---------|-------|-------------|
| `OpenAIChatRequest` | 10 | Request body OpenAI-compatible |
| `OpenAICompatibleProvider` | 21 | Proveedor OpenAI-compatible |
| `OpenAICompatibleProvider::new()` | 41 | Constructor |
| `OpenAICompatibleProvider::generate_question()` | 116 | Genera pregunta |
| `OpenAICompatibleProvider::provide_explanation()` | 133 | Genera explicación |
| `OpenAICompatibleProvider::reformulate_concept()` | 148 | Reformula concepto |
| `OpenAICompatibleProvider::chat_completion()` | 160 | Chat |
| `OpenAICompatibleProvider::list_models()` | 193 | Lista modelos |

---

## ANDROID NATIVO — `src-tauri/gen/android/`

| Archivo | Descripción |
|---------|-------------|
| `app/src/main/AndroidManifest.xml` | Declara el servicio de accesibilidad y los permisos |
| `app/proguard-rules.pro` | Conserva `ParentalBridge` y `ParentalBlockService` |
| `app/src/main/java/es/benjamin/mates/MainActivity.kt` | Inicializa `ParentalBridge`, guarda la activity y manda la tarea a segundo plano con atrás |
| `app/src/main/java/es/benjamin/mates/ParentalBlockService.kt` | `AccessibilityService`: mide uso, ticker, overlay y ciclo de vida propio |
| `app/src/main/java/es/benjamin/mates/ParentalBridge.kt` | Puente con Rust, permisos, allowlist y ajustes |
| `app/src/main/res/layout/overlay_bloqueo.xml` | Overlay de bloqueo |
| `app/src/main/res/xml/accessibility_service_config.xml` | Configuración del servicio de accesibilidad |
| `app/src/main/res/drawable/ic_parental_sad.xml` | Icono del overlay |
| `app/src/main/res/values/strings.xml` | Textos del servicio y overlay |

Si se regenera `gen/android` con `pnpm android:init`, hay que volver a aplicar estos cambios.

---

## SCRIPTS

### `scripts/bump-version.mjs`
Script para incrementar versión (patch/minor) en `package.json` y `src-tauri/Cargo.toml`.

---

## ARCHIVOS DE CONFIGURACIÓN

| Archivo | Descripción |
|---------|-------------|
| `package.json` | Dependencias: Svelte 5, Tauri API v2, Vite 6 |
| `tsconfig.json` | Strict TS, ES2020, bundler resolution |
| `svelte.config.js` | Preprocessor vite |
| `vite.config.js` | Puerto 1420, HMR condicional, ignora src-tauri |
| `index.html` | Entrypoint HTML con `#app` |
| `.editorconfig` | Configuración editor |
| `.gitignore` | node_modules, dist, target, .env |
