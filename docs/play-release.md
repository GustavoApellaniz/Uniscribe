# Publicação na Google Play — checklist para a primeira vez

Guia passo a passo para quem publica o UniScribe pela primeira vez. Os requisitos
abaixo foram conferidos em 2026-11-20 nas fontes oficiais citadas. A Play Console
muda com frequência: confirme os textos e os prazos na própria tela antes de agir.

Fontes principais:

- Teste fechado para contas pessoais novas:
  https://support.google.com/googleplay/android-developer/answer/14151465?hl=pt-br
- Cadastro de conta de desenvolvedor (taxa e verificação de identidade):
  https://support.google.com/googleplay/android-developer/answer/6112435
- Gráficos da ficha da loja (ícone, destaque e capturas):
  https://support.google.com/googleplay/android-developer/answer/9866151
- Formulário Segurança dos dados (Data safety):
  https://support.google.com/googleplay/android-developer/answer/10787469
- Firebase App Check para AI Logic: https://firebase.google.com/docs/ai-logic/app-check
- Governança de dados do Firebase AI Logic: https://firebase.google.com/docs/ai-logic/data-governance
- Termos da Gemini API: https://ai.google.dev/gemini-api/terms

---

## Fase 0: decisões antes de começar

- **Plano do projeto Gemini (decidido: plano gratuito).** O projeto usa o plano
  gratuito da Gemini Developer API. Pelos termos desse plano, o áudio e o texto
  enviados ao Gemini podem ser usados pelo Google para melhorar seus produtos,
  inclusive com revisão humana. Isso está refletido na política de privacidade,
  nos termos de uso, nas telas do app (divulgação de primeiro uso) e no Data
  safety (Fase 10). Fonte: https://ai.google.dev/gemini-api/terms (redireciona
  para https://aistudio.google.com/docs/terms).
- [ ] **Domínio/site da política.** Hoje está como `https://uniscribe-placeholder.web.app`.
  Troque pelo endereço real antes de publicar.
- [ ] **E-mail de contato.** Substitua `CONTACT_EMAIL` nos documentos de `docs/` e
  em `playstore/`.
- [ ] **Revisão jurídica** da política de privacidade e dos termos de uso (ambos são modelos).

---

## Fase 1: conta de desenvolvedor da Play Console

- [ ] Use uma conta Google dedicada ao projeto, com acesso ao seu e-mail de
  contato.
- [ ] Acesse https://play.google.com/console e escolha **Conta pessoal**
  (a conta de organização exige CNPJ/empresa e não tem a regra de testes da
  etapa 6 para contas criadas depois de 13/11/2023).
- [ ] Pague a **taxa única de US$ 25** com cartão de crédito ou débito (cartões
  pré-pagos não são aceitos). Confira o valor na tela de pagamento.
- [ ] Preencha os dados do perfil público (nome do desenvolvedor, e-mail, telefone,
  endereço). O nome do desenvolvedor aparece na loja.
- [ ] Faça a **verificação de identidade**: envie documento com foto. Os dados
  do documento devem ser idênticos aos informados no cadastro. A verificação
  pode levar alguns dias úteis.
- [ ] Enquanto a verificação estiver pendente, você consegue usar o console, mas
  não consegue publicar o app.

Fonte: https://support.google.com/googleplay/android-developer/answer/6112435

---

## Fase 2: projeto Firebase

- [ ] Acesse https://console.firebase.google.com e crie um projeto (por exemplo,
  `uniscribe`).
- [ ] Mantenha o projeto no plano gratuito (sem Cloud Billing), conforme a Fase 0.
- [ ] Ative **Firebase AI Logic** e escolha o backend **Gemini Developer API**.
  Não coloque chave de API do Gemini no app.
- [ ] Ative o **Remote Config** e crie as chaves `gemini_model` (padrão
  `gemini-2.5-flash`) e `max_recording_minutes` (padrão `60`).
- [ ] Adicione um **app Android** no Firebase, com o pacote (`applicationId`) exato
  do `app/build.gradle`. Baixe o `google-services.json` e coloque em `app/`. Este
  arquivo não contém segredo, mas mantenha-o fora de repositórios públicos se
  preferir.
- [ ] Deixe o SHA-256 para a Fase 6 (ele vem da Play Console depois do primeiro
  envio para o Play App Signing).

---

## Fase 3: chave de upload (keystore)

Gere a chave **fora do repositório**. Faça backup em local seguro: se você perder
a chave de upload, precisará de um processo de redefinição com o Google.

- [ ] Gere a chave com `keytool` (JDK 17 instalado):

  ```bat
  keytool -genkeypair -v -storetype PKCS12 ^
    -keystore C:\secure\uniscribe-upload.jks ^
    -alias upload -keyalg RSA -keysize 2048 -validity 10000
  ```

  No Git Bash, use `\` no final da linha em vez de `^`.

- [ ] Crie `keystore.properties` na raiz do projeto (ou em outra pasta segura) com
  este formato. **Não commite este arquivo**; confirme que está no `.gitignore`.

  ```properties
  storeFile=C:/secure/uniscribe-upload.jks
  storePassword=SENHA_DO_KEYSTORE
  keyAlias=upload
  keyPassword=SENHA_DA_CHAVE
  ```

- [ ] Configure o `signingConfigs.release` do Gradle para ler esse arquivo. Nunca
  coloque senhas no código-fonte ou no APK.
- [ ] Guarde uma cópia do `.jks` e das senhas em um gerenciador de senhas.

---

## Fase 4: App Check (Play Integrity)

- [ ] No Firebase: **Build > App Check > Apps**, registre o app Android com o
  provedor **Play Integrity**.
- [ ] Ative a aplicação do App Check para o **Firebase AI Logic** (há uma tela
  específica para isso no console). Confira a data de aplicação obrigatória na
  página atual da documentação, porque as fontes consultadas dão datas diferentes
  (início de julho de 2026 e 2 de novembro de 2026).
- [ ] Para testes locais, use o provedor **debug** e registre o token de debug que
  aparece no Logcat. O token de debug não deve ser usado em builds publicados.
- [ ] Teste um build de release em um aparelho real pela trilha de teste interno:
  o App Check precisa aceitar o app; caso contrário, as chamadas ao Gemini falham.

Fonte: https://firebase.google.com/docs/ai-logic/app-check

---

## Fase 5: gerar o bundle de release

- [ ] Confirme a versão em `app/build.gradle` (`versionCode` incrementa a cada
  envio; `versionName` é o texto visível).
- [ ] Confirme que `usesCleartextTraffic=false` no build release (ver `docs/android.md`).
- [ ] Confirme que a `GEMINI_API_KEY` não está no APK.
- [ ] Rode, com JDK 17, na raiz do projeto:

  ```bat
  gradlew.bat lint
  gradlew.bat test
  gradlew.bat bundleRelease
  ```

  (No Git Bash ou em Linux/macOS, use `./gradlew`.)

- [ ] O arquivo gerado fica em `app/build/outputs/bundle/release/app-release.aab`.
  Este é o arquivo que você envia à Play Console (não o APK).

---

## Fase 6: criar o app e configurar o Play App Signing

- [ ] Na Play Console: **Criar app**. Escolha nome, idioma padrão (português do
  Brasil ou inglês), tipo **App**, **Gratuito**.
- [ ] Aceite as declarações de desenvolvedor e as políticas do programa.
- [ ] Vá em **Configurar > Integridade do app > Assinatura do app**, mantenha o
  **Google Play App Signing** ativo e envie o `.aab` assinado com a chave de upload.
- [ ] Depois do envio, copie o **SHA-256 do certificado de assinatura do app**
  (a chave gerenciada pelo Google, não a sua chave de upload) e adicione-o nas
  configurações do app Android no Firebase. Sem isso, o Play Integrity não valida
  o app publicado.
- [ ] Preencha o Firebase com esse SHA-256 e revise a configuração do App Check.

---

## Fase 7: ficha da loja (Store listing)

Textos (já prontos em `playstore/`):

- [ ] Título: `playstore/listings/pt-BR/title.txt` e `en-US/title.txt` (até 30 caracteres).
- [ ] Descrição curta: `short-description.txt` (até 80 caracteres).
- [ ] Descrição completa: `full-description.txt` (até 4000 caracteres, texto simples).

Gráficos (exatos):

| Recurso | Tamanho | Formato | Quantidade | Pasta |
|---|---|---|---|---|
| Ícone do app | 512 × 512 px | PNG de 32 bits com alpha, até 1024 KB | 1 | `playstore/graphics/icon/` |
| Imagem de destaque | 1024 × 500 px | JPEG ou PNG de 24 bits, sem alpha | 1 | `playstore/graphics/feature-graphic/` |
| Capturas de celular | lado mín. 320 px, máx. 3840 px; proporção máx. 2:1 | JPEG ou PNG de 24 bits, sem alpha | 2 a 8 | `playstore/graphics/phone-screenshots/` |
| Capturas de tablet 7" | 1080 a 7680 px por lado; 16:9 ou 9:16 | JPEG ou PNG de 24 bits, sem alpha | recomendado 4 ou mais | `playstore/graphics/seven-inch-screenshots/` |
| Capturas de tablet 10" | igual ao de 7" | igual ao de 7" | recomendado 4 ou mais | `playstore/graphics/ten-inch-screenshots/` |

- [ ] Capture as telas no app em execução (não use mockups de design).
- [ ] Não use branco puro, preto ou cinza muito escuro como fundo da imagem de destaque.

Fonte: https://support.google.com/googleplay/android-developer/answer/9866151

Outros campos:

- [ ] **E-mail de contato da loja** (`CONTACT_EMAIL`).
- [ ] **Site** (`https://uniscribe-placeholder.web.app`).
- [ ] **Política de privacidade (URL)**: publique a política em
  `<site>/privacy.html`. O arquivo do repositório é Markdown; gere a versão HTML
  antes de publicar e confirme que a URL abre sem login.

---

## Fase 8: classificação de conteúdo

- [ ] Em **Política > Classificação de conteúdo**, responda ao questionário IARC.
- [ ] Respostas coerentes com o app: sem violência, sem conteúdo sexual, sem
  apostas, sem substâncias controladas. Há interação com conteúdo gerado pelo
  usuário e uso de IA para gerar texto; informe isso no questionário.
- [ ] Aplique a classificação gerada. Ela é necessária para publicar.

---

## Fase 9: público-alvo e conteúdo

- [ ] **Público-alvo:** marque faixas etárias de **13 anos ou mais**. Não marque
  faixas para crianças, porque o app não é direcionado a crianças (ver
  `docs/privacy/privacy-policy.md`, seção 9).
- [ ] **Anúncios:** responda **Não, o app não contém anúncios**.
- [ ] **Aplicativo de notícias:** não.
- [ ] **Acesso ao app:** informe que o app não exige login e está disponível sem conta.

---

## Fase 10: formulário Segurança dos dados (Data safety)

Preencha com as respostas abaixo. São as declarações do app atual. Se o plano do
Gemini mudar (Fase 0) ou o app passar a enviar outros dados, atualize o formulário.
O áudio é compartilhado com o Google (Gemini), que pode usá-lo para melhorar seus
produtos, inclusive com revisão humana, por causa do plano gratuito.

| Pergunta | Resposta | Observações |
|---|---|---|
| Coleta ou compartilha dados de usuários? | **Sim** | O áudio sai do aparelho para o Gemini. |
| Dados são criptografados em trânsito? | **Sim** | HTTPS em todas as chamadas ao Google. |
| Usuários podem solicitar exclusão de dados? | **Sim** | Exclusão do histórico no app, desinstalação e e-mail de contato. |
| **Áudio** (gravações de voz ou som) | Coletado: **Sim**. Compartilhado: **Sim**, com o Google (Gemini), que pode usar o áudio para melhorar produtos, inclusive com revisão humana (plano gratuito). | Finalidade: **Funcionalidade do app**. Obrigatório para a função principal. Não é opcional. |
| **Conteúdo gerado pelo usuário** (transcrição, resumo) | Coletado: **Sim**. Compartilhado: **Sim** (ida ao Gemini, com o mesmo uso pelo Google descrito acima). | Use a categoria "Outros conteúdos gerados pelo usuário", se disponível. Finalidade: funcionalidade do app. Obrigatório. |
| **Identificadores de dispositivo ou outros IDs** (Firebase: ID de instalação do app) | Coletado: **Sim**. Compartilhado: **Sim** se o Firebase enviar ao Google, conforme sua análise. | Finalidade: operação e segurança (App Check). Verifique o que o SDK envia antes de marcar. |
| **Diagnósticos** (registros de erro) | **Não**, a não ser que você ative o Crashlytics. | Se ativar, declare **Sim** na categoria correspondente. |
| Localização, contatos, fotos, arquivos, informações financeiras, mensagens | **Não** | |
| Anúncios e perfil publicitário | **Não** | |

Pontos de atenção:

- A Play define "coletado" como dado enviado do aparelho e "compartilhado" como
  transferência a terceiros. A Play também isenta alguns prestadores de serviço que
  agem em seu nome; o enquadramento do Google como prestador ou terceiro é uma
  decisão sua. A tabela adota a declaração mais conservadora.
- Você é responsável pela exatidão do formulário. Atualize quando a prática mudar.

Fonte: https://support.google.com/googleplay/android-developer/answer/10787469

---

## Fase 11: trilhas de publicação

A ordem para contas pessoais novas é esta:

1. **Teste interno** (`Testar e lançar > Teste interno`): até 100 testadores, sem
   revisão. Use para validar o build e o App Check.
2. **Teste fechado** (`Testar e lançar > Teste fechado`): obrigatório para contas
   pessoais novas antes da produção. Veja a Fase 12.
3. **Produção** (`Testar e lançar > Produção`): solicite o acesso após cumprir a
   regra de testes e envie o release para revisão.

Teste aberto é opcional e não conta para a regra da Fase 12.

- [ ] Para cada trilha, crie uma versão, adicione as notas de versão
  (`playstore/release-notes/pt-BR/default.txt` e `en-US/default.txt`, até 500
  caracteres) e envie o `.aab`.
- [ ] Use o mesmo `versionCode` apenas se o envio anterior for descartado. Cada
  novo envio precisa de um `versionCode` maior.

---

## Fase 12: regra de teste para contas pessoais novas

Conta pessoal criada depois de 13/11/2023 precisa de teste fechado com:

- **pelo menos 12 testadores**, inscritos no teste fechado;
- **14 dias consecutivos** com esses 12 testadores inscritos, antes de solicitar o
  acesso à produção;
- o pedido de acesso à produção é feito manualmente no Play Console, depois de
  cumprir o requisito.

Cuidados:

- Se algum testador sair ou for removido, a contagem de 14 dias deve ser refeita
  (confirme na tela do Play Console; a Ajuda diz que os dias precisam ser
  consecutivos).
- Testadores precisam aceitar o convite e instalar o app pelo link de opt-in.
- Use testadores reais (amigos, colegas, comunidade). Não crie contas falsas.

Fonte: https://support.google.com/googleplay/android-developer/answer/14151465?hl=pt-br

---

## Fase 13: envio para revisão e produção

- [ ] Todas as seções do painel ficaram verdes (**Painel de políticas** e
  **Configuração do app**).
- [ ] Confirme que o app abre, grava, transcreve e exporta o `.txt` no build de
  release de teste interno.
- [ ] Solicite acesso à produção (depois da Fase 12) e envie o release para revisão.
- [ ] Acompanhe e-mails da Play Console. Se houver rejeição, leia o motivo, corrija e
  envie uma nova versão com `versionCode` maior.

---

## Fase 14: depois de publicar

- [ ] Monitore avaliações, erros do App Check e cotas do Gemini no Firebase.
- [ ] Mantenha a política de privacidade e o Data safety alinhados com o app.
- [ ] Ao trocar o modelo (`gemini_model` no Remote Config), revise a política de
  privacidade se o fornecedor ou a forma de processamento mudar.

---

## Verificação deste checklist

Fontes consultadas em 2026-11-20:

- Teste fechado para contas pessoais: https://support.google.com/googleplay/android-developer/answer/14151465?hl=pt-br
- Taxa de US$ 25 e verificação de identidade: https://support.google.com/googleplay/android-developer/answer/6112435
- Gráficos da ficha da loja: https://support.google.com/googleplay/android-developer/answer/9866151
- Data safety: https://support.google.com/googleplay/android-developer/answer/10787469
- App Check no Firebase AI Logic: https://firebase.google.com/docs/ai-logic/app-check
- Termos da Gemini API: https://ai.google.dev/gemini-api/terms
