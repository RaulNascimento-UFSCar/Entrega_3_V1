package br.ufscar.dc.dsw.config;

import br.ufscar.dc.dsw.dao.IUsuarioDAO;
import br.ufscar.dc.dsw.domain.EspecieAnimal;
import br.ufscar.dc.dsw.domain.FaixaEtaria;
import br.ufscar.dc.dsw.domain.SexoGato;
import br.ufscar.dc.dsw.service.spec.IGatoService;
import br.ufscar.dc.dsw.service.spec.IUsuarioService;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Profile("persistente & !test & !dev")
public class CargaDemonstracao implements SmartInitializingSingleton {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transacao;
    private final IUsuarioService usuarios;
    private final IUsuarioDAO contas;
    private final IGatoService animais;
    private final String senha;

    @Autowired
    public CargaDemonstracao(JdbcTemplate jdbc, TransactionTemplate transacao, IUsuarioService usuarios,
                             IUsuarioDAO contas, IGatoService animais, @Value("${demo.senha}") String senha) {
        this.jdbc = jdbc;
        this.transacao = transacao;
        this.usuarios = usuarios;
        this.contas = contas;
        this.animais = animais;
        this.senha = senha;
    }

    @Override
    public void afterSingletonsInstantiated() {
        transacao.executeWithoutResult(status -> carregar());
    }

    private void carregar() {
        if (!"adocao_gatos".equals(jdbc.queryForObject("SELECT DATABASE()", String.class))) {
            throw new IllegalStateException("A carga de exemplos exige o banco principal adocao_gatos.");
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT aplicada FROM carga_demo WHERE versao = 1 FOR UPDATE", Boolean.class))) {
            return;
        }

        long ana = criarConta("Ana Demo", "ana.demo");
        long leo = criarConta("Leo Demo", "leo.demo");
        animais.cadastrar(ana, "Lua", EspecieAnimal.GATO, "Gata tranquila que gosta de companhia.",
                FaixaEtaria.ADULTO, SexoGato.FEMEA, "ana@example.invalid", true);
        animais.cadastrar(leo, "Bento", EspecieAnimal.CAO, "Cão brincalhão que gosta de passeios.",
                FaixaEtaria.FILHOTE, SexoGato.MACHO, "leo@example.invalid", true);
        animais.cadastrar(ana, "Pipoca", EspecieAnimal.COELHO, "Coelho curioso e acostumado a pessoas.",
                FaixaEtaria.ADULTO, SexoGato.MACHO, "ana@example.invalid", true);
        jdbc.update("UPDATE carga_demo SET aplicada = TRUE WHERE versao = 1");
    }

    private long criarConta(String nome, String login) {
        String base = login;
        int sufixo = 2;
        while (contas.existsByLoginNormalizado(login)) {
            login = base + "." + sufixo++;
        }
        usuarios.cadastrar(nome, login, senha);
        return contas.findByLoginNormalizado(login).orElseThrow().getId();
    }
}
