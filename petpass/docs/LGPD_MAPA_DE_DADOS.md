# Mapa de dados do portal

Versão 2026-12-01. Controlador, razão social, encarregado e canal de contato: [PREENCHER]. Bases legais propostas para revisão da equipe e do orientador. A equipe deve definir os prazos legais, contratados com terceiros e de backup antes de uso com titulares reais.

| Dado | Finalidade | Base proposta | Quem recebe | Prazo no Pet Pass |
|---|---|---|---|---|
| UID, nome e e-mail | Login, cadastro, identificação e papel | Execução do serviço | Firebase/Google, API e hospedagem AWS | Até exclusão da conta. O provedor tem ciclo próprio. |
| Telefone, cidade, UF | Perfil e contato | Execução do serviço | API e AWS. Contato de loja aprovada pode ser público | Até correção ou exclusão |
| CNPJ da loja | Credenciamento | Execução do serviço | Lojista responsável, administração, API e AWS | Até exclusão |
| Endereço, CEP, pino e fotos | Cadastro e mapa público da loja | Execução do serviço e divulgação solicitada | Administração, AWS, público após aprovação. ViaCEP/BrasilAPI recebem CEP, Nominatim recebe endereço. IBGE fornece cidades. OSM recebe requisições de tiles | Até correção ou exclusão |
| Localização atual do visitante | Ordenar lojas por distância | Consentimento | API e navegador. O mapa carrega tiles da região | Memória da página durante a busca |
| Pets | Perfil do tutor | Execução do serviço | Tutor, API e AWS | Até exclusão do pet ou conta |
| Assinatura, cobranças fictícias, consumo e voucher | Liberar cota, prestação de contas e histórico | Execução do serviço. Eventual obrigação legal a validar | Tutor, API, AWS e lojista do atendimento, com nome reduzido na tela | Até exclusão da identidade. Registros de cota e cobrança ficam dissociados. Prazo final [PREENCHER] |
| Mensagens e contexto de planos | Responder à conversa | Consentimento | Chat e Groq | Até 20 mensagens por sessão no servidor, expiração por inatividade de 2 h e limpeza horária. Retenção da Groq conforme contrato [PREENCHER] |
| Fatos do pet, lembretes, notificações | Personalização opcional do assistente | Consentimento | Chat em SQLite, tutor e Groq quando usados no contexto de resposta | Até apagar ou após 90 dias sem uso, mais o intervalo de limpeza de até 1 h |
| ID token e identificador da sessão do chat | Autenticar requisições e manter a conversa na aba | Execução do serviço | SDK Firebase, Nginx, API e chat | Token de cerca de uma hora; renovação pelo SDK. Identificador de conversa em sessionStorage |
| Aceite, versão e data | Demonstrar aceite e pedir novo aceite | Execução do serviço e prestação de contas | API, AWS e titular na exportação | Até exclusão da conta |
| IP, contadores e logs | Operação e controle de abuso | Legítimo interesse sujeito à avaliação da equipe | Nginx, chat, operadores de hospedagem | Janela de limite por IP de 1 min, com expurgo de chaves em memória. Contagem diária agregada. Docker limita tamanho e quantidade dos arquivos de log. Prazo do ALB/AWS [PREENCHER] |
| Backups | Recuperação do serviço | Segurança e continuidade | Operadores autorizados de infraestrutura | [PREENCHER]. Cópias vencidas devem ser eliminadas e exclusões reconciliadas após restauração |

A Groq, o Google e outros fornecedores podem processar dados fora do Brasil. Registre regiões, contratos e garantias de transferência internacional antes do uso em produção. O navegador também guarda cache de cidades e a sessão de login. A página Termos de uso e privacidade e os avisos do chat e do mapa descrevem esses usos.

GET /v1/me/dados exporta o perfil e os registros vinculados. DELETE /v1/me remove o cadastro, pets e dados do chat, dissocia o histórico financeiro e tira a loja do mapa. O portal tenta excluir o usuário autenticado no Firebase com o SDK. Se o provedor exigir login recente, o portal informa a pendência. Para clientes REST sem SDK, a equipe deve concluir essa etapa no Firebase. Em exclusão de administrador, retire o UID de bootstrap antes de reiniciar a API.
