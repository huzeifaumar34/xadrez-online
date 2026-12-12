# Xadrez Online (Android · Kotlin · Firebase)

Jogo de xadrez para Android, **somente online, 2 jogadores** (sem bot). Um jogador cria uma sala e recebe um **ID**; o outro entra digitando esse ID. Feito para jogar com um amigo distante, distribuído por **APK direto** (sem Play Store).

## Stack

| Parte | Escolha |
|---|---|
| Linguagem | Kotlin |
| Interface | Jetpack Compose (Material 3) |
| Backend | Firebase: Authentication anônima + Firestore (fases 2+) |
| Build | GitHub Actions (Gradle 8.9, JDK 17, AGP 8.5.2, Kotlin 2.0.20) |
| Desenvolvimento | Debian no Termux + Git/GitHub |
| minSdk / targetSdk | 26 / 34 |

## Estrutura

```
xadrez-online/
├── PROJETO.md                      ← este arquivo
├── app/google-services.json        ← config do Firebase (usado a partir da Fase 2)
├── .github/workflows/build.yml     ← roda testes e gera o APK
├── settings.gradle.kts, build.gradle.kts, gradle.properties
└── app/
    ├── build.gradle.kts
    └── src/
        ├── main/java/com/xadrez/online/
        │   ├── MainActivity.kt
        │   ├── GameViewModel.kt        ← estado da tela
        │   ├── engine/                 ← motor de xadrez (Kotlin puro, sem Android)
        │   │   ├── Piece.kt            (Side, PieceType, Piece, Move, Sq, Castling)
        │   │   ├── Position.kt         (regras, lances legais, FEN)
        │   │   └── Game.kt             (histórico, desfazer, fim de jogo)
        │   └── ui/
        │       ├── BoardView.kt        ← tabuleiro de madeira + peças animadas
        │       └── GameScreen.kt       ← tela principal + diálogo de promoção
        └── test/java/com/xadrez/online/engine/
            ├── PerftTest.kt            ← valida o gerador de lances (valores oficiais)
            └── RulesTest.kt            ← mate, afogamento, en passant, roque...
```

**Decisão importante:** o motor de xadrez não depende de Android. Isso permite testá-lo no Actions e reaproveitá-lo na Fase 3 (validar lances vindos do Firebase).

## Como compilar (sem Android Studio)

1. No Termux, dentro da pasta do projeto:
   ```bash
   git init
   git add .
   git commit -m "Fase 1: tabuleiro local"
   git branch -M main
   git remote add origin https://github.com/SEU_USUARIO/xadrez-online.git
   git push -u origin main
   ```
2. No GitHub: aba **Actions** → workflow **Build APK**. Ele roda os testes e compila.
3. Ao terminar, abra a execução e baixe o artefato **xadrez-online-debug-apk** (um .zip com o `app-debug.apk`).
4. Instale no celular (permita "instalar apps de fontes desconhecidas").

Não há `gradlew` no projeto: o Actions instala o Gradle 8.9 sozinho (`gradle/actions/setup-gradle`).

## Assinatura do APK (keystore)

Gerar **uma vez** no Termux (guarde o arquivo e as senhas; se perder, não dá para atualizar o app por cima):

```bash
pkg install openjdk-17
keytool -genkeypair -v -keystore xadrez.jks -alias xadrez \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 xadrez.jks > xadrez.jks.b64
```

Cadastrar 4 **Secrets** no GitHub (repositório → Settings → Secrets and variables → Actions):

| Secret | Valor |
|---|---|
| `KEYSTORE_BASE64` | conteúdo de `xadrez.jks.b64` |
| `KEYSTORE_PASSWORD` | senha do keystore |
| `KEY_ALIAS` | `xadrez` |
| `KEY_PASSWORD` | senha da chave (a mesma do keystore, se você aceitou o padrão) |

Com os Secrets, o Actions gera também o **`xadrez-online-release-apk`** (assinado). Ao criar uma tag `v*` (ex.: `git tag v0.2.0 && git push origin v0.2.0`) o APK vai para o **GitHub Releases**, com link de download para o seu amigo.

Nunca faça commit do `.jks` (o `.gitignore` já bloqueia `*.jks`).

## Fases

- [x] **Fase 0 – Preparação:** repositório, workflow do Actions. *(Projeto Firebase: criar na Fase 2.)*
- [x] **Fase 1 – Tabuleiro local:** regras completas (xeque, xeque-mate, afogamento, roque, en passant, promoção, material insuficiente, 50 lances, tripla repetição), dois jogadores no mesmo aparelho, desfazer, virar tabuleiro.
- [ ] **Fase 2 – Login e salas:** login anônimo, criar sala (ID curto), entrar com ID, tela de espera, sorteio de cores.
- [ ] **Fase 3 – Partida online:** sincronizar lances pelo Firestore em tempo real, só joga quem está na vez, fim de jogo e desistência.
- [ ] **Fase 4 – Segurança e robustez:** regras do Firestore, reconexão, abandono, sala inválida/cheia.
- [ ] **Fase 5 – Acabamento:** lista de lances, sons, relógio (opcional), oferta de empate, revanche.
- [ ] **Fase 6 – Distribuição:** assinar o APK (keystore nos Secrets do GitHub) e publicar no GitHub Releases.

## Rascunho do modelo de dados (Fase 2/3, ainda não implementado)

Coleção `salas`, documento = ID da sala:

```
salas/{id}
  status:   "aguardando" | "jogando" | "finalizada"
  brancas:  uid
  pretas:   uid
  fen:      posição atual
  lances:   ["e2e4", "e7e5", ...]
  vez:      "brancas" | "pretas"
  resultado: null | "brancas" | "pretas" | "empate"
```

## Estado atual (Fase 1.1)

- Visual: tabuleiro de madeira com moldura, peças com gradiente e sombra, fundo escuro.
- Animação: as peças deslizam entre as casas (também no roque, en passant, desfazer e "Nova").
- Ícone: torre de marfim sobre fundo xadrez de madeira (ícone adaptativo, exige Android 8+).
- Assinatura via GitHub Actions (ver seção acima).

- Toque numa peça para ver os lances possíveis (ponto = casa livre, anel = captura).
- Último lance e rei em xeque ficam destacados.
- Botões: **Nova**, **Desfazer**, **Virar**.
- Tela fixa em modo retrato. Ícone do app é o padrão do Android (ícone próprio fica para a Fase 5).
- O APK gerado é *debug* (já vem assinado com a chave de debug, instala normalmente).
