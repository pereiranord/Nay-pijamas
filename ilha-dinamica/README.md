# Ilha Dinâmica

App Android de "ilha" de notificações em volta da câmera. Grátis, sem anúncios, sem conta, sem coleta de dados.
Kotlin + Jetpack Compose, visual de vidro líquido (biblioteca Backdrop), Android 8 ou mais novo.

## Versões (flavors)
- **github** — distribuída pelos Releases do GitHub, com atualizador embutido (único uso de internet).
- **play** — para a Play Store: sem atualizador, sem internet, sem permissão de instalar apps.

## Compilar
Requer JDK 21 e Android SDK com `platforms;android-37.2`.
```
./gradlew assembleGithubDebug        # APK de teste
./gradlew assembleGithubRelease      # APK assinado (precisa da chave, veja abaixo)
./gradlew bundlePlayRelease          # AAB para a Play Store
./gradlew recordRoborazziGithubDebug # gera os prints das telas em app/build/shots
```

## Publicar uma versão
1. Escreva as novidades em `ilha-dinamica/notes/<versão>.md` com as seções `<!-- lang:pt -->`, `<!-- lang:en -->`, `<!-- lang:es -->`
   (o app mostra a seção no idioma de quem usa).
2. Crie e envie a tag: `git tag ilha-dinamica-v0.2.0 && git push origin ilha-dinamica-v0.2.0`.
3. O workflow **Ilha Dinâmica — release** compila, assina e publica o APK (github) e o AAB (play) no Release.
   O app procura releases cujo nome da tag começa com `ilha-dinamica-v`.

## Chave de assinatura
O workflow precisa dos secrets `ILHA_KEYSTORE_BASE64`, `ILHA_KEYSTORE_PASSWORD`, `ILHA_KEY_ALIAS`, `ILHA_KEY_PASSWORD`.
Localmente, use as mesmas variáveis de ambiente (com `ILHA_KEYSTORE_PATH`) ou um `keystore.properties` (ignorado pelo git).
**Nunca** faça commit da chave. Se a chave for perdida, as atualizações não instalam por cima.

## Mudar para o repositório novo
Em `app/build.gradle.kts` troque `UPDATE_REPO`; em `ui/screens/SubScreens.kt` troque `PRIVACY_URL`; copie os 4 secrets.

## Esconder os pop-ups do Android (opcional)
Precisa de uma permissão dada pelo computador, uma vez:
`adb shell pm grant com.pereiranord.ilhadinamica android.permission.WRITE_SECURE_SETTINGS`

## Estrutura
- `island/` — motor da ilha: janelas, controlador, eventos do sistema, mídia, gestos
- `island/ui/` — desenho da ilha (geometria, cartões, efeitos)
- `service/` — leitor de notificações, acessibilidade, serviço em primeiro plano
- `ui/` — telas do app (tour, calibração, abas, ajustes), componentes de vidro
- `data/` — ajustes, eventos, histórico local, backup
- `update/` — atualizador (só no flavor github; `src/play` tem uma versão vazia)
- Textos: `res/values` (inglês), `values-pt`, `values-es`

## Fonte e licenças
Inter (SIL OFL 1.1), Backdrop, AndroidX/Compose, CameraX, ZXing (Apache 2.0).
