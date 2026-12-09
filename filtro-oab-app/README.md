# Filtro OAB — app Android para organizar clientes dos TXT de consulta OAB

APK nativo (Kotlin + Jetpack Compose). **Sem permissão de internet**: os dados nunca saem do aparelho
(o backup na nuvem também está desligado).

📦 APK pronto: [`apk/FiltroOAB-v2.1.apk`](apk/FiltroOAB-v2.1.apk) (Android 8 ou mais novo)

## Como funciona
- Ao importar, o app pergunta o **nome do advogado** daquele TXT (dá pra mudar depois pelo menu ⋮).
- **Importar TXT** (ou "Abrir com → Filtro OAB" direto do WhatsApp). Cada TXT vira um arquivo com ID: `TXT #001`, `TXT #002`…
- Depois de ler o arquivo o app pergunta: **Salvar no aparelho** ou **Só visualizar** (este some ao fechar o app; dá pra salvar depois pelo menu ⋮).
- O leitor pega o que vem **antes dos `:`** como categoria e o que vem **depois** como valor.
  Cada `PROCESSO:` abre um bloco novo e a linha `---` fecha o bloco. `· NOME:` dentro do polo ativo/passivo começa uma pessoa nova
  (dá pra ter várias pessoas por polo). As linhas sem `:` continuam o campo anterior, por exemplo a lista `1. 📞 (11) 99999-9999`.
  Todos os telefones viram botões que abrem o WhatsApp, além do botão de ligar e do de copiar.
- **Tela inicial**: busca por advogado, nome, OAB, #id **ou telefone** (mostra de quem é o número e abre o cliente), resumo geral e lista de TXT, ordenada por mais recentes, mais clientes, menos clientes, maior valor, mais pendentes…
- **Dentro do TXT**: busca (nome, CPF com ou sem pontos, telefone, nº do processo, advogado), chips de status com contagem,
  **CPF com botão de copiar no próprio cartão**, **ordenações empilháveis** (ex.: Maior valor + Mais velho + Maior renda,
  somando pontos ou por prioridade 1º/2º/3º) e um **filtro avançado** em que cada filtro ligado restringe mais a lista com estas opções:
  - faixas de valor da causa, renda e idade (com atalhos)
  - período da data de início e do último movimento
  - tribunal, classe, assunto e órgão julgador (com contagem)
  - tem telefone / renda / idade
  - **regras livres sobre qualquer categoria do TXT** (contém, não contém, é igual, preenchido, vazio)
- **Status do cliente**: Não foi · Já foi · Retornar · Fechado · Descartado. Também dá pra favoritar, escrever anotações e
  marcar vários de uma vez (segurar o dedo num cartão).
- **Quem é quem pelas cores**: tudo do cliente é **verde** (CPF, telefones/WhatsApp) e os advogados são **roxo clarinho**.
  O texto `ADVOGADO: Fulano (CPF: ...); Advogado: Beltrana (CPF: ...)` vira um advogado separado para cada nome, com o CPF
  para copiar (no cartão e na tela do cliente). No filtro avançado dá para filtrar por advogado e por "tem advogado", e no filtro
  de exclusão dá para tirar quem já tem advogado.
- **Animações**: troca de tela deslizando, cartões que reagem ao toque, lista que se reorganiza animada ao filtrar/ordenar,
  números do painel contando, ✓ ao copiar, estrela que pula ao favoritar, entrada em cascata na tela do cliente.
- **Painel de números** na tela inicial (soma dos TXT ativos) e dentro de cada TXT (só daquele TXT): clientes, com renda,
  telefones, valor em causas, progresso e contagem por status.
- **Filtro de exclusão** (ícone da lixeira com linhas): manda de uma vez para a lixeira quem não tem renda (vazia ou 0), quem tem renda
  abaixo/acima de um valor, sem idade, idade abaixo/acima, sem telefone, valor da causa baixo ou um status. Também dá para excluir
  os clientes da lista filtrada, ou manter só eles. A aba **"Filtros completos"** tem todas as opções do filtro avançado
  (advogado, tribunal, classe, assunto, órgão, valor, renda, idade, datas, texto, regras livres) com **"Excluir esses"** ou
  **"Manter só esses"**. Ex.: manter só os clientes de um advogado, inclusive os processos que têm 2 advogados.
- **Lixeira de 30 dias** para clientes e TXTs inteiros: restaurar, apagar de vez ou esvaziar. Depois de 30 dias o item some sozinho.
- **Arquivar TXT** (menu ⋮): sai da lista principal e dos totais e fica no ícone de caixa (Arquivados) da barra de cima.
- **Filtros persistentes**: a busca, os filtros e a ordenação de cada TXT (e do "Todos") ficam guardados no aparelho e
  continuam lá depois de fechar o app.
- **Todos**: junta os clientes de todos os TXT numa lista só. O app também avisa quando o mesmo processo aparece em outro TXT.

## Menu de baixo e Ajustes (v1.7)

- **Barra fixa embaixo**: Início · Clientes · Arquivados · Lixeira · Ajustes (com contadores).
- **Senha do app** (4 a 6 números): guardada só como hash, nunca o número. Pede ao abrir e ao voltar
  depois de um tempo (na hora, 1, 5 ou 15 min). 5 erros = espera 30 s. Esqueceu: só apagando os dados do app.
- **Digital / rosto** para destravar (quem confere é o próprio Android, nada sai do celular).
- **Esconder a tela**: fica preta nos apps recentes e bloqueia print.
- **WhatsApp**: escolher WhatsApp normal ou Business, e uma **mensagem pronta** com códigos que viram os dados do cliente:
  `{primeiro}` `{nome}` `{valor}` `{processo}` `{advogado}` `{oab}` `{tribunal}` `{classe}` `{assunto}` `{orgao}` `{data}`.
  Aceita também `[código]`, maiúscula/acento e apelidos (`{causa}`, `{número}`, `{vara}`, `{meunome}`). Nos Ajustes, é só tocar no código para inserir.
- **Tema** claro, escuro ou igual ao celular.
- **Dados**: quanto ocupa no aparelho e "Apagar tudo" (pede para digitar APAGAR).

## Fichas (v1.9 / v2.0)

- **Deslizar para o lado** troca de ficha; as setas de cima também. A ordem fica fixa desde que a ficha foi aberta:
  mudar a situação (Já foi, Fechado...) não tira a ficha da sequência.
- **Telefones na ficha**: adicionar números novos e marcar números do TXT como desatualizados.
- **Mensagem pronta** no fim da ficha: a mensagem dos Ajustes já preenchida com os dados da ficha (e de todos os processos do mesmo CPF em `{processos}`), com botão **Copiar mensagem** — serve mesmo se o WhatsApp não abrir.
- **Mesma pessoa por CPF**: a ficha mostra os outros processos do mesmo CPF (em qualquer TXT ativo).
  Processos na lixeira, TXT na lixeira e TXT arquivado **não entram**. Os que não passam no filtro da lista
  aparecem recolhidos como "fora do filtro" e não vão na mensagem.
- **Juntar fichas do mesmo CPF** (nos filtros): uma ficha por pessoa na lista.
- **Mensagem pronta**: 25 códigos, incluindo `{processos}` (processos múltiplos: número e valor de cada processo do CPF),
  `{qtdprocessos}`, `{valortotal}`, `{saudacao}`, `{hoje}`, `{cpf}`, `{idade}`, `{renda}`, `{telefone}`, `{reu}`,
  `{movimentacao}`, `{ultimadata}`, `{link}`, `{advcliente}`.

## v2.1

- **Situação um de cada vez**: na lista, Todos / Não foi / Já foi / Retornar / Fechado / Descartado / Favoritos mostram só um grupo por vez (não misturam). No filtro avançado também; o filtro de exclusão continua aceitando vários.
- **Mensagem pronta na ficha** (no lugar da "ficha em texto").
- **Tutorial**: aparece sozinho no primeiro uso, passo a passo (o que é o TXT e o formato, importar, cada TXT separado, Início, lista, ficha, Clientes, Arquivados, Lixeira, Ajustes). Pode pular; em Ajustes → Sobre → "Ver tutorial de novo".

## Compilar
Precisa de JDK 17+ e do Android SDK (platform 35). Para manter a mesma assinatura (e assim atualizar o app sem perder os dados),
coloque `filtrooab.jks` e `keystore.properties` em `app/keystore/`. Esses arquivos **não** vão para o git.
```
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest      # testes do leitor/filtros + capturas de tela
```
`exemplo/exemplo_ficticio.txt` traz um TXT de exemplo com dados inventados.
