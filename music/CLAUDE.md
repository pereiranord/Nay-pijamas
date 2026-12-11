# CLAUDE.md

Contexto do projeto. Leia inteiro antes da primeira tarefa.

## O que e

Player de musica para Android com acabamento de app de streaming (referencia
visual: Mochy). Toca os arquivos do celular, toca e baixa do YouTube /
YouTube Music via yt-dlp embutido, edita metadados e embute letra
sincronizada. Uso proprio: um usuario so, decisoes especificas em vez de
medianas.

Fica em `music/` dentro do repositorio `Nay-pijamas` (nao foi possivel criar
repositorio proprio). As releases do app usam tag `music-v*`; as outras
releases do repo sao de outro projeto e o atualizador ignora.

## Stack

- Kotlin, Compose (tudo), minSdk 24, compileSdk/targetSdk 35, JVM 17
- Media3 (ExoPlayer + MediaSessionService), Room, DataStore, OkHttp, Coil 3
- Haze 1.6 (vidro/blur), youtubedl-android 0.18 (yt-dlp + Python + ffmpeg + QuickJS)
- jaudiotagger (MP3/M4A/FLAC/Vorbis) + gravador proprio de Ogg Opus (`core`)
- Testes: JUnit4 em JVM puro, so no `:core`

## Estrutura

```
core/   logica pura, sem Android: LRC/YRC, normalizacao e score de candidato,
        gravador de tag Opus, regra de scrobble, argumentos do yt-dlp,
        versao/atualizacao, recomendacao da tela inicial, superelipse
app/    tudo que depende de Android: player, telas, download, tags, Last.fm
```

Logica que da pra testar em JVM vai para o `core`, com teste.

## Comandos

```bash
./gradlew :core:test              # 41 testes, segundos
./gradlew :app:assembleRelease    # precisa de MUSIC_KEYSTORE_PASSWORD (env) ou music.keystore.password (local.properties)
./gradlew :app:lintDebug
```

Sem a senha, o release sai assinado com a chave de debug e NAO instala por
cima da versao do usuario. A chave e `app/keystore/release.p12` (PKCS12
protegido pela senha; pode ficar no repo publico). Perder a senha = o
usuario tem que desinstalar para atualizar.

## Publicar uma versao

1. Subir `appVersion` em `app/build.gradle.kts`.
2. `./gradlew :core:test :app:assembleRelease`
3. Release no GitHub com tag `music-vX.Y.Z` e o APK anexado (`*.apk`).
   O app procura sozinho uma vez por dia (Ajustes > Atualizacoes).

## Decisoes tomadas

| Decisao | Por que |
|---|---|
| Baixar/tocar do YouTube via yt-dlp **permitido** (decisao do usuario em 2026-12-11, revertendo a anterior) | uso proprio; e o motivo do app existir |
| Spotify: so metadado e playlist, nunca audio | audio do Spotify tem DRM; quebrar e crime (Lei 9.610 art. 107). Playlist do Spotify -> busca no YouTube -> baixa |
| yt-dlp atualiza de dentro do app (auto semanal + botao) | o YouTube quebra o yt-dlp a cada poucas semanas; APK novo para isso seria lento demais |
| Download vai para cache, e enriquecido la, e so entao copiado para Music/ | Android 11+ nao deixa criar .part/.jpg em Music/ sem acesso total |
| Clipe vai para Movies/Pereira Music com o mesmo nome do audio | Android so aceita video em Movies/DCIM |
| Letra: tag embutida > .lrc > cache > LRCLIB > NetEase > Kugou | sincronizada de qualquer um ganha de texto puro do primeiro |
| Gravador de Opus proprio | jaudiotagger nao escreve Opus, e Opus e o melhor formato do YouTube |
| Biblioteca vem do MediaStore, sem tabela propria de faixas | dois indices discordam |
| Room sem migracao destrutiva | historico, favorito e playlist o usuario criou |
| Chaves do Last.fm digitadas pelo usuario, guardadas so no aparelho | repositorio e publico |
| Blur real so em overlay (barra, mini-player, faixa da status bar) | hazeEffect dentro da propria hazeSource amostra a si mesmo |
| R8 ligado com keep de jackson/jaudiotagger | tira ~50 MB de dex (icones); os dois usam reflexao |

## Falta

1. Login Spotify (PKCE) e Google/YouTube Music (OAuth) para importar
   playlists. Precisa de client ID registrado pelo usuario. Existe um modulo
   `musicsync` de uma conversa anterior (fora do repo) com PKCE, matcher e
   exportacao M3U8/CSV; depende de `TrackKeys.normalize` -> usar `TextNorm`.
2. Capa animada (Apple `editorialVideo`).
3. Arrastar para reordenar fila/playlist.

## Armadilhas conhecidas

- **Gesto antes do graphicsLayer** que desloca o elemento; depois, o no de
  ponteiro anda junto e o arrasto morre no primeiro pixel.
- **Durante arrasto e `snapTo`**, nunca `animateTo`.
- Coluna pedida ao MediaStore que nao existe derruba a consulta inteira
  (ex.: `album_artist` antes do Android 11).
- `.lrc` na pasta Music sem acesso total: o Android recusa.
- YouTube: erro "Sign in to confirm" / "nsig" = yt-dlp velho. Atualizar.

## Convencoes

- Comentarios em portugues, so explicando *por que*.
- Nomes de arquivo/classe/funcao em ingles; texto de UI em portugues.
- Sem acento e sem emoji em `.kt`.
- Erro de rede: transitorio (re-tenta) vs definitivo (nao re-tenta). Nunca
  engolir excecao em silencio; nunca re-tentar para sempre.
- Nada de `!!` fora de teste.

## Como verificar

Logica pura: teste primeiro. Visual e gesto: nao da para verificar aqui (sem
emulador arm64); diga isso em vez de afirmar que funciona.
