package br.ufscar.dc.dsw;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.env.StandardEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AplicacaoContextoTest {

    @Test
    void componentesComDependenciasUsamAutowiredNoConstrutor() throws ClassNotFoundException {
        var ambiente = new StandardEnvironment();
        ambiente.setActiveProfiles("persistente");
        var scanner = new ClassPathScanningCandidateComponentProvider(true, ambiente);
        for (var bean : scanner.findCandidateComponents("br.ufscar.dc.dsw")) {
            Class<?> classe = Class.forName(bean.getBeanClassName());
            var construtores = classe.getDeclaredConstructors();
            if (construtores.length == 1 && construtores[0].getParameterCount() == 0) continue;
            assertEquals(1, construtores.length, classe.getName());
            assertTrue(construtores[0].isAnnotationPresent(Autowired.class), classe.getName());
        }
    }

    @Test
    void contextoDaAplicacaoInicia() {
    }
}
