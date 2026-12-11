Entrega 3 — Plataforma de adoção de animais

1. Inicie o MySQL Server 8.4 na porta 3306. No MySQL Workbench, conecte-se como administrador, abra criar_banco.sql e execute o arquivo inteiro.
2. No IntelliJ IDEA, abra a pasta Entrega_4_V1, selecione o JDK 17 e aguarde o Maven carregar as dependências do pom.xml.
3. Execute AdocaoGatosApplication pelo botão verde. Abra http://localhost:8080 no navegador.
4. Em uma instalação nova, entre com ana.demo e a senha AdocaoDemo2026! ou crie sua conta.

Testes: no IntelliJ, abra Maven > Lifecycle > test. Os testes usam o banco separado adocao_gatos_test.

Moderação (opcional): após cadastrar sua própria conta, confira seu ID e login no Workbench. Substitua os dois valores abaixo, execute e entre novamente no site.
UPDATE adocao_gatos.usuario SET administrador = TRUE WHERE id = 123 AND login_normalizado = 'seu.login';
