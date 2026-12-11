# Pereira Music

Player de musica para Android: toca o que esta no celular, toca e baixa do
YouTube Music, corrige metadados, embute letra sincronizada e faz scrobble no
Last.fm. Visual com vidro desfocado e cantos continuos.

## Instalar

Baixe o APK da release `music-v*` mais recente em
https://github.com/pereiranord/Nay-pijamas/releases e abra no celular.
Depois disso o app avisa sozinho quando sair versao nova.

## O que tem

- Tela inicial: aleatorias ("sortear"), recentes, mais tocadas, "mais como"
  seus artistas, historico, playlists, artistas e albuns
- Player em tela cheia: capa se dissolvendo no fundo desfocado, selo do
  formato (OPUS, FLAC...), letra palavra por palavra, fila, clipe
- Busca no celular e no YouTube Music; tocar sem baixar
- Downloads: formato e qualidade escolhidos uma vez (Opus, M4A, MP3), clipe
  opcional, capa/nome/album/ano/letra corrigidos sozinhos; colar link ou
  compartilhar do app do YouTube; playlist inteira
- Editor de metadados: campos, capa, letra de 3 provedores, sincronizar letra
  na mao, correcao em lote
- Last.fm: scrobble, now playing, love, fila offline
- Atualizacao do app pelo GitHub e do yt-dlp por dentro do app

## Compilar

```bash
cd music
./gradlew :core:test :app:assembleRelease
```

GPL-3.0.
