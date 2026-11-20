# UniScribe — interface do MVP

O repositório tem dois clientes: web estático (`frontend/`) e Android nativo
(`app/`). Ambos expõem o mesmo fluxo mínimo:

```text
Start Listening -> gravando -> Stop -> Processing... -> resumo -> Copy / Export .txt
```

## Referência de UX

O fluxo toma apenas padrões de usabilidade de ferramentas como Otter.ai e
Notta:
início/parada em um toque, estado visível, texto e resumo separados, e ações
de copiar/exportar. Nenhuma tela, marca ou implementação desses produtos foi
copiada.

## Web (Firebase Hosting)

Site estático, sem build, em `frontend/`: módulos ES nativos e SDK do Firebase
carregado de `gstatic.com` (versão fixa em `frontend/app.js`, `FIREBASE_VERSION`).
Segue `docs/ai-contract.md`: grava (`MediaRecorder`) ou recebe um arquivo de
áudio, chama o Gemini direto via Firebase AI Logic (App Check com reCAPTCHA
Enterprise), mostra título/resumo/pontos-chave/transcrição, guarda histórico
no IndexedDB e exporta `.txt`/copia. Sem chave de API no cliente.

Limites: áudio de até 14 MB (a requisição inline do Gemini aceita ~20 MB e o
base64 aumenta ~33%); o app grava a 24 kbps e encerra sozinho ao atingir o
limite de tamanho ou `max_recording_minutes` (Remote Config, padrão 60).
Conteúdo da IA é renderizado como texto, nunca como HTML.

### Configuração (uma vez)

1. Crie um projeto no Firebase Console (plano Spark serve para começar) e
   registre um **app da Web**; copie o objeto de configuração para
   `frontend/firebase-config.js`. Enquanto houver `YOUR_...`, o site mostra
   "não configurado".
2. Em **AI Logic**, habilite a Gemini Developer API (backend "Gemini Developer
   API") para o projeto.
3. **App Check > Apps > Web**: crie uma chave **reCAPTCHA Enterprise**
   (domínios: o `*.web.app`/`*.firebaseapp.com` e o domínio próprio), registre-a
   no App Check e coloque a chave de site em `recaptchaEnterpriseSiteKey`.
   Depois de validar o tráfego, ative a **aplicação (enforcement)** para
   Firebase AI Logic. Em `localhost`, o app ativa o provedor de debug e imprime
   um token no console: registre-o em "Gerenciar tokens de debug".
4. **Remote Config**: crie `gemini_model` (`gemini-2.5-flash`) e
   `max_recording_minutes` (`60`) e publique.
5. No Google Cloud, restrinja a chave de API web por referrer (domínios do
   site) e às APIs necessárias.
6. Substitua `CONTACT_EMAIL` em `frontend/privacy.html` e `frontend/terms.html`
   (e revise-os contra `docs/privacy` e `docs/legal`) e ajuste
   `.firebaserc` (`uniscribe-placeholder`) para o ID real do projeto.

### Teste local e deploy

```bash
python -m http.server 3000 --directory frontend   # http://localhost:3000
firebase login
firebase deploy --only hosting
```

O deploy automático opcional está em `.github/workflows/frontend-ci.yml`: com o
secret `FIREBASE_SERVICE_ACCOUNT` e a variável `FIREBASE_PROJECT_ID`, cada push
na `main` publica o site. Cabeçalhos de segurança (CSP, Permissions-Policy
`microphone=(self)` etc.) ficam em `firebase.json`. O service worker guarda
apenas arquivos estáticos; incremente `CACHE` em `frontend/sw.js` se mudar a
lista de arquivos.

## Android nativo

O módulo `:app` usa Views nativas para evitar uma dependência de UI. Ele:

1. mostra uma divulgação antes de solicitar `RECORD_AUDIO`;
2. grava em cache com `MediaRecorder` (AAC/M4A, 44,1 kHz, mono);
3. faz upload multipart para o endpoint Python configurado no build;
4. mostra o processamento, o resumo e as ações de copiar/exportar via Storage
   Access Framework;
5. cancela a captura ao sair da atividade e não continua gravando em segundo
   plano.

O cliente não contém `GEMINI_API_KEY`. A configuração de endpoint, HTTPS e
limitações está em `docs/android.md`.

## Estados e falhas

- Permissão negada: a tela continua utilizável e orienta como conceder a
  permissão depois.
- Internet indisponível: o backend pode falhar explicitamente; o app Android
  mostra erro e preserva a gravação apenas durante a requisição.
- Resposta vazia: o cliente não transforma um resultado vazio em sucesso.
- Exportação: UTF-8 em arquivo `.txt`; o Android usa o seletor de documentos do
  sistema.

## Testes

O build Android deve ser executado em uma máquina com JDK, SDK e
emulador/dispositivo:

```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
```
