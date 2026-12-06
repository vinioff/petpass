# Pet Pass

Projeto acadêmico com um [portal web, API Spring Boot e PostgreSQL/PostGIS](petpass/) e um [app Android](android/). O portal atende visitantes, tutores, lojistas e administradores. O app tem telas para tutores, gerentes e administradores.

## Funcionalidades

| Fluxo | Portal | Android |
| --- | --- | --- |
| Cadastro, login e perfil | Firebase Auth para e-mail, senha e recuperação de acesso. A API `/v1/me` mantém papel, situação e aceite dos termos no PostgreSQL. O tutor edita seus dados e o lojista atualiza o perfil da loja. | Firebase Auth para cadastro de tutor, verificação do e-mail e login. O Firestore guarda perfil, papel e situação em `usuarios/{uid}`. |
| Pets e fotos | O tutor cadastra, edita e remove pets e fotos pela API `/v1/tutor/pets`. Os dados e as fotos do portal ficam no PostgreSQL. | O cadastro em `usuarios/{uid}/pets` usa Firestore. Em **Perfil → Meus pets**, abra um pet para adicionar, trocar ou remover a foto com o seletor de fotos do Android. |
| Busca de lojas | Mapa público e detalhes de lojas aprovadas, fornecidos pela API de parceiros. O credenciamento e a administração das lojas usam a API. | A tela **Pet Shops** filtra por nome ou endereço as lojas ativas da coleção `petshops` do Firestore. |
| Agendamento | O assistente virtual registra combinados e lembretes no SQLite do chat. O combinado fica na conversa e o pet shop precisa ser contatado pelo tutor. | O tutor escolhe pet, loja, horário e serviços. O app grava em `agendamentos` no Firestore e mostra o próximo atendimento. |
| Planos e adesão | Catálogo Silver, Gold e Platinum pela API. O tutor solicita adesão a uma loja credenciada e acompanha o pedido em **Minha assinatura**. A loja ativa a assinatura pelo painel. | O simulador de pagamento das telas de planos grava o plano do pet no Firestore. A adesão à loja e a assinatura que libera vouchers são geridas no portal. |
| QR e resgate | O lojista gera um QR de uso único para um serviço. O tutor pode resgatar pelo portal usando a câmera ou o código. | **Resgatar voucher** lê o QR do portal ou aceita o código manual. Na confirmação, o app usa o token do Firebase para consultar `GET /v1/me` e chamar `POST /v1/tutor/check-ins/resgatar`. O **Check-in** de agendamento é um fluxo separado que atualiza o Firestore. |
| Painéis | Tutor com assinatura, cotas, pets e histórico. Lojista com solicitações de adesão, check-in, atendimentos, cancelamentos, relatórios e CSV. Admin com análise de credenciamento e gestão de acesso. | Início do tutor com seleção de pet, plano e agenda. Gerente com lista de atendimentos. Admin com contagens de usuários, lojas e agendamentos e gestão do acesso de tutores. Esses painéis consultam o Firestore. |

### Onde a foto do Android fica

Cada foto fica na área privada do app no aparelho, fora do backup automático. O arquivo é associado ao UID do tutor e ao ID do documento do pet no Firestore. O app reduz fotos grandes a até 1.024 pixels no maior lado e salva uma cópia em JPEG. A foto aparece após reabrir o app. Cancelar o seletor ou falhar ao ler ou salvar a nova imagem preserva a foto anterior. Pets antigos exibem o avatar padrão até receberem uma foto.

A foto do Android fica nesse aparelho, sem sincronização com o Firestore, com o portal ou entre aparelhos. Limpar os dados do app ou desinstalá-lo apaga a cópia local. As fotos do portal pertencem aos pets cadastrados pela API, com IDs próprios.

## Rodar o portal

Instale Docker e Docker Compose V2. Na raiz deste repositório, execute:

```sh
cd petpass
cp .env.example .env
chmod 600 .env
```

Preencha `DB_ADMIN_PASSWORD`, `DB_MIGRATION_PASSWORD` e `DB_PASSWORD` com três valores diferentes. Gere um valor de exemplo para cada campo com `openssl rand -hex 24`. Mantenha o `.env` local.

Use o mesmo projeto Firebase em `FIREBASE_PROJECT_ID`, em [firebase-config.js](petpass/petpass-portal/portal/firebase-config.js) e em `android/app/google-services.json`. Habilite o provedor de e-mail e senha no Firebase Auth. Para aprovar uma loja no ambiente local, crie uma conta administrativa no Firebase Auth e informe o UID e o e-mail dela em `ADMIN_FIREBASE_UID` e `ADMIN_EMAIL` antes da primeira subida.

Para demonstração do pagamento simulado, use esta configuração:

```dotenv
PETPASS_BIND_ADDRESS=127.0.0.1
PETPASS_PORT=3000
CORS_ORIGINS=http://localhost:3000
PAGAMENTO_MODO=simulado
DEMONSTRACAO=true
```

```sh
docker compose up -d --build --wait
docker compose ps
curl -fsS http://localhost:3000/health
curl -fsS http://localhost:3000/v1/planos
```

Abra [http://localhost:3000/portal/](http://localhost:3000/portal/). No Compose, o Nginx serve o portal e a API na mesma origem. O portal usa essa origem por padrão, com rotas da API sob `/v1`. O chat usa `GROQ_API_KEY` quando configurada. O [guia de operação](petpass/LEIA-ME.md) cobre configuração, implantação e backup.

## Rodar o Android

Abra [android/](android/) no Android Studio. Use JDK 17 ou superior, SDK e Build Tools 36 e um emulador ou celular com Android 13 (API 33) ou superior. Para usar outro projeto Firebase, registre o app `com.petpass.tutor`, use o `google-services.json` correspondente e configure Auth e Firestore para os fluxos do app. [Compatibilidade do Android Gradle Plugin](https://developer.android.com/build/releases/agp-9-0-0-release-notes).

A partir da raiz do repositório, com o portal na porta 3000 e um emulador iniciado:

```sh
cd android
./gradlew :app:testDebugUnitTest :app:assembleDebug
adb -e install -r app/build/outputs/apk/debug/app-debug.apk
adb -e shell am start -n com.petpass.tutor/.LoginActivity
```

O APK de debug usa `http://10.0.2.2:3000` por padrão. Esse endereço aponta para o computador que executa o emulador. [Rede do Android Emulator](https://developer.android.com/studio/run/emulator-networking-address).

Para testar no celular via USB, habilite a depuração USB, autorize o computador e confirme a conexão com `adb devices`. Execute em `android/`:

```sh
adb -d reverse tcp:3000 tcp:3000
./gradlew :app:assembleDebug -PpetpassApiBaseUrl=http://127.0.0.1:3000
adb -d install -r app/build/outputs/apk/debug/app-debug.apk
adb -d shell am start -n com.petpass.tutor/.LoginActivity
```

Com o redirecionamento por USB, a porta do portal pode continuar publicada no loopback do computador. Para usar a rede local, exponha o portal em `PETPASS_BIND_ADDRESS=0.0.0.0` em uma rede de teste e compile com uma origem como `-PpetpassApiBaseUrl=http://192.168.1.50:3000`. Em release, use `-PpetpassReleaseApiBaseUrl=https://petpass.exemplo.com`. Essas opções recebem somente a origem, sem `/v1`. [Comandos do ADB](https://developer.android.com/tools/adb).

## Da adesão ao resgate no celular

1. **Prepare as contas.** Use o mesmo login Firebase no portal e no Android. Para uma conta nova, cadastre o tutor pelo Android, verifique o e-mail e cadastre um pet. Entre no portal com o mesmo e-mail e conclua o perfil de tutor e o aceite dos termos. Para a loja, cadastre um lojista no portal e aprove o credenciamento no painel administrativo.
2. **Solicite a adesão no portal.** Como tutor, abra [Planos](http://localhost:3000/portal/#planos-tutor), escolha o plano, toque em **Solicitar adesão na loja**, selecione uma unidade credenciada e confirme. Confira **Minha assinatura** enquanto aguarda a ativação.
3. **Ative no painel da loja.** Como lojista da unidade escolhida, abra [Solicitações de adesão](http://localhost:3000/portal/#solicitacoes-adesao), selecione o pedido e confirme **Ativar plano**. A ativação libera a cota de vouchers do tutor.
4. **Gere o QR.** No painel do lojista, abra [Check-in](http://localhost:3000/portal/#checkin), escolha um serviço coberto pelo plano e toque em **Gerar QR Code**. Mantenha o QR aberto durante o resgate.
5. **Confirme no celular.** Abra **Resgatar voucher** na tela inicial do Android, escaneie o QR ou digite o código exibido pela loja, revise e confirme. Confira loja, serviço e saldo no comprovante. No portal, o lojista pode ver o atendimento e o tutor pode consultar o histórico.

## O que ainda precisa de validação

- Homologue o fluxo completo de adesão, ativação e resgate com contas reais de teste no mesmo projeto Firebase, incluindo QR expirado ou já usado e plano sem cota. Os testes unitários do Android verificam a integração HTTP com um servidor local simulado.
- Valide as regras e os índices do Firestore do ambiente escolhido com os papéis de tutor, gerente e admin. Confira o agendamento do tutor no painel do gerente e a leitura de QR de agendamento com dados de teste. As lojas, os perfis e os pets de Firestore e PostgreSQL têm cadastros independentes.
- Valide o resgate pela câmera em um celular físico com a URL de API do ambiente de homologação.

## Documentos do projeto

- [Documentação do projeto (PDF)](petpass/docs/Pet-Pass-Documentacao.pdf)
- [Como executar localmente (PDF)](petpass/docs/Pet-Pass-Como-Executar.pdf)
- [Referência da API (PDF)](petpass/docs/Pet-Pass-Referencia-da-API.pdf)
- [Integração da API com o app](petpass/docs/INTEGRACAO_APP_MOBILE.md)
- [Relatório de homologação do portal](petpass/RELATORIO_FINAL.md)
- [Pacote completo para download](petpass-docker-aws.zip)
