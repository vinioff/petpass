# Login do app e teste no Postman

App e portal usam o projeto Firebase petpass-18ac1. Cada pessoa entra com a própria conta. O SDK obtém um ID token de aproximadamente uma hora e o renova. A API decide papel e status no PostgreSQL. Não use token fixo, token de administrador, arquivo .env ou chave Groq no app.

A URL local padrão é http://localhost:3000/v1. No emulador Android use http://10.0.2.2:3000/v1 se o Docker está no computador hospedeiro. Num aparelho físico, informe o IP do computador na rede de testes e configure PETPASS_BIND_ADDRESS nesse IP. Use uma rede controlada e contas descartáveis. Para redes externas, use HTTPS no túnel temporário ou no domínio do ALB. Produção: https://[PREENCHER-DOMINIO]/v1. Somente o Nginx deve publicar porta.

Exemplo para um cliente JavaScript com Firebase Auth e sessão de teste já iniciada:

```js
const idToken = await getAuth().currentUser.getIdToken();
const resposta = await fetch(base + "/me", {
  headers: { Authorization: "Bearer " + idToken }
});
if (!resposta.ok) throw new Error("Sessão ou cadastro indisponível");
const perfil = await resposta.json();
```

## Seed das duas contas de demonstração

No Firebase Authentication de homologação, habilite Email/Senha e crie dois usuários de teste com senhas distintas, descartáveis e guardadas no gerenciador da equipe. Copie o UID e o e-mail de cada usuário para DEMO_TUTOR_UID, DEMO_TUTOR_EMAIL, DEMO_LOJISTA_UID e DEMO_LOJISTA_EMAIL no .env local. Suba um projeto Compose separado com SPRING_PROFILES_ACTIVE=dev e volume novo. O seed cria os dois perfis de forma idempotente. O lojista começa pendente. Na primeira entrada, leia e aceite a versão dos termos. A conta lojista ainda precisa cadastrar a loja e ser aprovada. A API não cria senhas nem eleva perfis existentes. Em prod o seed permanece desligado.

## Postman

1. Em um ambiente local e privado do Postman configure `base`, `firebaseWebApiKey`, `emailTeste`, `senhaTeste` e `idToken`. Mantenha as credenciais em valores locais do Vault ou variáveis sensíveis. Não exporte valores nem sincronize a coleção com eles.
2. Faça POST em `https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key={{firebaseWebApiKey}}`. Use JSON `{"email":"{{emailTeste}}","password":"{{senhaTeste}}","returnSecureToken":true}`. A web key vem da configuração pública do mesmo projeto.
3. Em pós-resposta, salve apenas no ambiente local: `if (pm.response.code === 200) pm.environment.set("idToken", pm.response.json().idToken);`. Configure Authorization → Bearer Token → `{{idToken}}` na coleção do Pet Pass. Refaça o login após expirar. Não imprima a resposta ou o token.
4. GET `{{base}}/me` retorna papel e status. Com 404, conclua o cadastro no portal ou envie POST /me com papel, nome, aceiteLgpd=true e termosVersao conforme a versão publicada. Quando termosAceitos divergir de termosVigentes, mostre os termos e, após consentimento, envie POST /me/termos com o campo versao. Com 401, confira expiração, emissor e projeto.

| Método | Caminho relativo à base /v1 | Uso |
|---|---|---|
| GET / POST | /me | Consultar ou cadastrar perfil |
| GET | /planos e /mapa | Catálogo e mapa públicos. X-Resultados-Truncados informa corte na lista |
| POST | /tutor/assinaturas | Contratar com planoCodigo |
| GET / PUT | /tutor/assinatura | Estado ou troca com planoCodigo |
| POST | /tutor/assinatura/cancelar | Encerrar o contrato |
| GET / POST | /tutor/pagamentos | Consultar cobranças e emitir ciclos devidos, idempotente |
| POST | /tutor/pagamentos/{id}/simular | Confirmar cobrança própria no modo simulado |
| GET | /tutor/cotas | Total, usadas e restantes do mês |
| POST | /tutor/check-ins/resgatar | Envie codigo de 5 dígitos ou token do QR |
| GET | /tutor/consumos | Histórico paginado com mês opcional em mes=AAAA-MM |
| GET / DELETE | /me/dados (GET) e /me (DELETE) | Exportar e excluir a própria conta |

Erros de negócio usam Problem Details. Exemplo: HTTP 422 com `{"status":422,"code":"SUBSCRIPTION_REQUIRED","detail":"Você precisa de uma assinatura ativa"}`. Use code para decisões, como QUOTA_EXHAUSTED, PAYMENT_DISABLED e TERMS_REQUIRED. O filtro de autenticação pode responder 401 sem JSON.
