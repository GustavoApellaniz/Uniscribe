# Política de Privacidade do UniScribe / UniScribe Privacy Policy

> **AVISO / NOTICE: MODELO PARA REVISÃO.** Este documento deve ser validado com
> assessoria jurídica antes de publicá-lo na Google Play. Os itens marcados como
> `[REVISAR: ...]` são pontos de revisão jurídica ou de confirmação no código.
>
> This document is a template that must be validated with legal counsel before
> publishing it on Google Play. Items marked `[REVIEW: ...]` are legal-review or
> code-confirmation points.

**Data de vigência / Effective date:** 2026-11-20
**Controlador / Controller:** Gustavo Fraga Apellaniz
**Contato / Contact:** CONTACT_EMAIL
**Site / Website:** https://uniscribe-placeholder.web.app

---

## Português

### 1. Quem somos e como falar conosco

O UniScribe é um aplicativo gratuito para gravar aulas, reuniões e notas de voz
e gerar uma transcrição (texto) e um resumo estruturado com inteligência
artificial. Esta política explica quais dados tratamos, para quê, quem mais
participa do tratamento e quais são seus direitos. Dúvidas e solicitações:
CONTACT_EMAIL.

### 2. Dados que tratamos

- **Áudio da gravação.** Captado pelo microfone somente quando você toca em
  Gravar e interrompido quando você toca em Parar ou sai do aplicativo. O app
  não grava em segundo plano.
- **Transcrição e resumo.** Texto gerado a partir do áudio: título, transcrição,
  resumo e pontos-chave.
- **Arquivos exportados.** Arquivos .txt que você salva ou compartilha pelo
  sistema. Depois de exportados, ficam sob seu controle.
- **Dados técnicos do serviço.** Para operar e proteger o serviço, o aplicativo
  usa o Firebase, que pode processar identificadores do app e do dispositivo,
  tokens de verificação de integridade (Firebase App Check, com Google Play
  Integrity no Android e reCAPTCHA Enterprise na Web) e valores de configuração
  remota (Firebase Remote Config). Não usamos esses dados para publicidade.

Não coletamos nome, e-mail, telefone, localização nem contatos. Não há cadastro
nem login.

### 3. Finalidades e base legal

Usamos os dados para: (a) gerar a transcrição e o resumo que você solicitou;
(b) manter o histórico no seu dispositivo; (c) proteger o serviço contra uso
indevido e manter sua funcionalidade. Quando a LGPD ou o GDPR exigirem, a base
legal é o seu consentimento, dado ao tocar em Gravar após a divulgação exibida
no app, e a execução do serviço que você pediu. Você pode retirar o
consentimento a qualquer momento deixando de usar a gravação e excluindo os
dados (seção 8).

### 4. Onde os dados são processados

**Processamento no dispositivo (Android).** Gravações, transcrições, resumos e
histórico ficam no armazenamento interno do app, no seu aparelho. Não mantemos
servidor próprio para guardar seu conteúdo.

**Processamento pelo Google.** Quando você pede uma transcrição, o áudio é
enviado diretamente pelo aplicativo ao Gemini, um modelo de IA do Google, por
meio do Firebase AI Logic (backend "Gemini Developer API"). A comunicação é
criptografada (HTTPS). Não existe chave de API do Gemini no aplicativo. O Google
processa o áudio para gerar a resposta e pode fazê-lo em infraestrutura
localizada fora do Brasil ou da União Europeia.

**Uso dos dados pelo Google (plano gratuito).** O UniScribe usa o plano gratuito
da Gemini Developer API. Pelos termos da Gemini API para esse plano, o conteúdo
enviado (áudio e texto) pode ser usado pelo Google para fornecer, melhorar e
desenvolver seus produtos e tecnologias de aprendizado de máquina, inclusive com
revisão humana. Por isso, **não grave informações sensíveis nem dados pessoais de
terceiros sem autorização.** Consulte os termos: https://ai.google.dev/gemini-api/terms

Estes termos do Google também se aplicam:

- Política de Privacidade do Google: https://policies.google.com/privacy
- Termos da Gemini API: https://ai.google.dev/gemini-api/terms
- Políticas de uso da Gemini API: https://ai.google.dev/gemini-api/docs/usage-policies
- Termos do Google Cloud: https://cloud.google.com/terms/
- Privacidade do Firebase: https://firebase.google.com/support/privacy
- Dados e governança do Firebase AI Logic: https://firebase.google.com/docs/ai-logic/data-governance

### 5. Compartilhamento e venda

- Não vendemos dados pessoais.
- Não compartilhamos seus dados com terceiros para publicidade.
- Compartilhamos o áudio e o texto gerado com o Google para processar a sua
  solicitação. Como o projeto usa o plano gratuito, o Google pode usar esse
  conteúdo para melhorar seus produtos, inclusive com revisão humana, como
  descrito na seção 4.
- Podemos divulgar dados se a lei exigir ou por ordem de autoridade competente.

### 6. Anúncios, compras e contas

O UniScribe é gratuito, não exibe anúncios, não tem compras dentro do app e não
exige conta.

### 7. Armazenamento e retenção

- **Histórico:** fica salvo somente no seu dispositivo, até você excluí-lo ou
  desinstalar o aplicativo.
- **Gravações temporárias:** o áudio fica em arquivo temporário do app durante o
  processamento e é removido depois do envio. `[REVISAR: confirme esse
  comportamento no código antes de publicar]`
- **Cópias no Google:** o Google mantém os dados enviados pelo prazo previsto nos
  termos e políticas listados na seção 4. O desenvolvedor não mantém cópia
  própria do seu áudio ou do seu texto.

### 8. Como excluir seus dados

- **Excluir itens do histórico:** dentro do app, em Histórico, exclua cada
  gravação ou todo o histórico. `[REVISAR: confirme o caminho exato na tela]`
- **Desinstalar:** remover o aplicativo apaga o histórico e os arquivos locais
  do dispositivo.
- **Versão Web:** limpe os dados do site no seu navegador (dados do site,
  armazenamento local e IndexedDB do domínio do aplicativo).
- **Dados já enviados ao Google:** para excluí-los, siga os canais e as
  ferramentas indicados nos termos do Google citados na seção 4, ou fale conosco
  em CONTACT_EMAIL para orientação.

### 9. Crianças e adolescentes

O UniScribe não é direcionado a crianças menores de 13 anos e não coleta
intencionalmente dados de crianças. Se você acredita que uma criança enviou
dados pelo aplicativo, escreva para CONTACT_EMAIL para que possamos excluí-los.
`[REVISAR: avalie as regras do ECA e o art. 14 da LGPD, que tratam de dados de
crianças e adolescentes, e o COPPA se o app for oferecido nos EUA]`

### 10. Seus direitos

**LGPD (Brasil).** Você pode solicitar: confirmação da existência de tratamento;
acesso aos dados; correção de dados incompletos, inexatos ou desatualizados;
anonimização, bloqueio ou eliminação de dados desnecessários; portabilidade;
informação sobre compartilhamentos; informação sobre a possibilidade de não
consentir e suas consequências; e revogação do consentimento. Você também pode
peticionar à Autoridade Nacional de Proteção de Dados (ANPD).

**GDPR (União Europeia / EEE / Reino Unido).** Você pode solicitar acesso,
retificação, apagamento, limitação do tratamento, portabilidade e oposição, e
pode retirar o consentimento a qualquer momento, sem afetar a licitude do
tratamento feito antes. Você também pode apresentar reclamação à autoridade de
proteção de dados do seu país.

Para exercer seus direitos, escreva para CONTACT_EMAIL. Responderemos no prazo
legal aplicável.

### 11. Segurança

Usamos HTTPS na comunicação com os serviços do Google, Firebase App Check para
impedir que clientes não autorizados usem o serviço, e não armazenamos chaves de
API no aplicativo. Nenhum sistema é totalmente seguro; por isso recomendamos
proteger o seu dispositivo com bloqueio de tela.

### 12. Alterações

Podemos atualizar esta política. Quando houver mudança relevante, informaremos
no aplicativo ou na página do site e indicaremos a nova data de vigência.

---

## English

### 1. Who we are and how to contact us

UniScribe is a free app to record lectures, meetings and voice notes and to
generate a transcript (text) and a structured summary with artificial
intelligence. This policy explains which data we process, why, who else takes
part in the processing and what your rights are. Questions and requests:
CONTACT_EMAIL.

### 2. Data we process

- **Recording audio.** Captured by the microphone only while you tap Record, and
  stopped when you tap Stop or leave the app. The app does not record in the
  background.
- **Transcript and summary.** Text generated from the audio: title, transcript,
  summary and key points.
- **Exported files.** .txt files you save or share through the system. Once
  exported, they are under your control.
- **Technical service data.** To run and protect the service, the app uses
  Firebase, which may process app and device identifiers, integrity tokens
  (Firebase App Check, with Google Play Integrity on Android and reCAPTCHA
  Enterprise on the web) and remote configuration values (Firebase Remote
  Config). We do not use this data for advertising.

We do not collect your name, email, phone number, location or contacts. There is
no sign-up or login.

### 3. Purposes and legal basis

We use the data to: (a) generate the transcript and summary you requested;
(b) keep the history on your device; (c) protect the service against misuse and
keep it working. Where LGPD or GDPR requires it, the legal basis is your consent,
given when you tap Record after the disclosure shown in the app, and the
performance of the service you requested. You can withdraw consent at any time by
stopping recordings and deleting the data (section 8).

### 4. Where data is processed

**On-device processing (Android).** Recordings, transcripts, summaries and
history are kept in the app's internal storage on your device. We do not run our
own server to store your content.

**Processing by Google.** When you request a transcript, the audio is sent
directly from the app to Gemini, a Google AI model, through Firebase AI Logic
(the "Gemini Developer API" backend). Communication is encrypted (HTTPS). No
Gemini API key is included in the app. Google processes the audio to generate the
response and may do so in infrastructure located outside Brazil or the European
Union.

**How Google uses the data (free tier).** UniScribe uses the free tier of the
Gemini Developer API. Under the Gemini API terms for this tier, the content you
submit (audio and text) may be used by Google to provide, improve and develop its
products and machine learning technologies, including through human review.
Therefore, **do not record sensitive information or other people's personal data
without permission.** See the terms: https://ai.google.dev/gemini-api/terms

These Google terms also apply:

- Google Privacy Policy: https://policies.google.com/privacy
- Gemini API Terms: https://ai.google.dev/gemini-api/terms
- Gemini API usage policies: https://ai.google.dev/gemini-api/docs/usage-policies
- Google Cloud Terms: https://cloud.google.com/terms/
- Firebase privacy: https://firebase.google.com/support/privacy
- Firebase AI Logic data governance: https://firebase.google.com/docs/ai-logic/data-governance

### 5. Sharing and sale

- We do not sell personal data.
- We do not share your data with third parties for advertising.
- We share the audio and the generated text with Google to process your request.
  Because the project uses the free tier, Google may use this content to improve
  its products, including through human review, as described in section 4.
- We may disclose data if required by law or by a competent authority.

### 6. Ads, purchases and accounts

UniScribe is free, shows no ads, has no in-app purchases and does not require an
account.

### 7. Storage and retention

- **History:** kept only on your device until you delete it or uninstall the app.
- **Temporary recordings:** audio is kept in a temporary file of the app during
  processing and removed after it is sent. `[REVIEW: confirm this behavior in the
  code before publishing]`
- **Copies at Google:** Google keeps submitted data for the period set out in the
  terms and policies listed in section 4. The developer keeps no separate copy of
  your audio or text.

### 8. How to delete your data

- **Delete history items:** in the app, under History, delete each recording or
  the whole history. `[REVIEW: confirm the exact screen path]`
- **Uninstall:** removing the app deletes the history and local files on the
  device.
- **Web version:** clear the site data for the app's domain in your browser
  (site data, local storage and IndexedDB).
- **Data already sent to Google:** to delete it, use the channels and tools
  described in the Google terms listed in section 4, or contact us at
  CONTACT_EMAIL for guidance.

### 9. Children and minors

UniScribe is not directed to children under 13 and does not knowingly collect
children's data. If you believe a child has sent data through the app, write to
CONTACT_EMAIL so we can delete it. `[REVIEW: assess children's rules under Brazil's
ECA, LGPD art. 14, and COPPA if the app is offered in the US]`

### 10. Your rights

**LGPD (Brazil).** You may request: confirmation that data is processed; access
to your data; correction of incomplete, inaccurate or outdated data; anonymization,
blocking or deletion of unnecessary data; portability; information about sharing;
information about the possibility of refusing consent and its consequences; and
revocation of consent. You may also complain to Brazil's National Data Protection
Authority (ANPD).

**GDPR (European Union / EEA / United Kingdom).** You may request access,
rectification, erasure, restriction of processing, portability and objection, and
withdraw consent at any time, without affecting the lawfulness of processing done
before. You may also lodge a complaint with the data protection authority of your
country.

To exercise your rights, write to CONTACT_EMAIL. We will respond within the
applicable legal deadline.

### 11. Security

We use HTTPS to communicate with Google services, Firebase App Check to prevent
unauthorized clients from using the service, and we store no API keys in the app.
No system is completely secure, so we recommend protecting your device with a
screen lock.

### 12. Changes

We may update this policy. For material changes we will inform you in the app or
on the website and show the new effective date.
