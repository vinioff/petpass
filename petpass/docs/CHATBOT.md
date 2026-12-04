# Assistente do Pet Pass

O widget no portal usa /chat-api/ na mesma origem. O Nginx encaminha ao Flask. O chat valida o Bearer em GET /v1/me, lê planos públicos e consulta a assinatura e as cotas do próprio tutor. Um lojista pode consultar informações gerais. Uma solicitação com token recusado recebe 401. O modelo recebe somente o contexto selecionado pelo servidor e não tem ferramentas para consultar outras contas, alterar pagamentos ou aprovar lojas.

| Função | Comportamento |
|---|---|
| Disponibilidade | CHATBOT_ENABLED=false oculta o widget. Com o serviço ativo e sem chave, o widget informa indisponibilidade. /health continua respondendo. |
| Consentimento | Antes de conversar, a pessoa aceita o envio de mensagens e contexto à Groq. A interface informa a possibilidade de erro e o caráter pessoal dos lembretes. |
| Visitante | Somente perguntas prontas, sem chamada ao modelo. Experimente “Como funciona o pagamento?” ou “Quais são os planos?”. |
| Limites | /start e /chat compartilham 10 requisições por IP por minuto e 120 por minuto por processo. /chat também debita uma mensagem do teto global diário antes de responder. CHAT_DAILY_LIMIT vale 1000 por padrão e persiste em SQLite por dia de São Paulo. |
| Memória | Histórico volátil de até 20 mensagens por sessão, removido após duas horas sem uso na limpeza horária. Fatos do pet e lembretes pessoais ficam no SQLite até 90 dias de inatividade, com limpeza horária. |
| Direitos | “Esquecer meus dados no assistente” apaga dados da conta. Exportação e exclusão pelo Perfil abrangem memória, conversas e lembretes. O direito funciona também com o chatbot desativado, desde que o serviço esteja acessível. |
| Operação | Um processo gunicorn com oito threads. Reiniciar descarta o histórico volátil. Um backup do volume chat-data conserva a memória persistente. |

A assinatura começa aguardando o Pix fictício. Os vouchers ficam disponíveis após confirmação no servidor. Atraso na renovação por três dias bloqueia o resgate. Troca preserva o consumo do mês. Cancelamento imediato sem reembolso é a regra provisória. O repasse continua em definição.

Nginx sobrescreve o cabeçalho de origem com o endereço da conexão. Para uso atrás de um ALB, configure o módulo realip do Nginx com os CIDRs exatos das sub-redes do balanceador, real_ip_header X-Forwarded-For e real_ip_recursive on. Restrinja a entrada ao grupo do ALB. Sem essa configuração clientes podem compartilhar o limite do balanceador. Não confie em endereços enviados diretamente por navegadores. O serviço chat não publica porta.

Teste local em petpass-chat: instale as dependências de requirements.txt num ambiente virtual, instale pytest nesse ambiente e rode `python -m pytest -q tests`. Os testes usam banco temporário e substituem o provedor. Um teste com a Groq real requer uma chave nova e consentimento.
