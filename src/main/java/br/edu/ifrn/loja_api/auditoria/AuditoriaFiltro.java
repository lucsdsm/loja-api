package br.edu.ifrn.loja_api.auditoria;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@ConditionalOnProperty(name = "app.auditoria.ativa", havingValue = "true", matchIfMissing = true)
public class AuditoriaFiltro extends OncePerRequestFilter {
    public static final String USUARIO = AuditoriaFiltro.class.getName() + ".usuario";
    public static final String ID_CRIADO = AuditoriaFiltro.class.getName() + ".idCriado";
    private static final Logger log = LoggerFactory.getLogger(AuditoriaFiltro.class);
    private final JdbcTemplate jdbc;

    public AuditoriaFiltro(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/")
                || "OPTIONS".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Instant ocorrido = Instant.now();
        boolean falhou = false;
        try {
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException e) {
            falhou = true;
            throw e;
        } finally {
            Object rota = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            String recurso = rota == null ? "/api/(rota não identificada)" : limitar(rota.toString(), 255);
            Object variaveis = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            String detalhes = "";
            if (variaveis instanceof Map<?, ?> mapa) {
                detalhes = mapa.entrySet().stream()
                        .filter(e -> e.getKey().toString().matches("[A-Za-z][A-Za-z0-9]*")
                                && e.getValue().toString().matches("[0-9]{1,19}"))
                        .map(e -> e.getKey() + "=" + e.getValue()).sorted().collect(Collectors.joining(", "));
            }
            Object criado = request.getAttribute(ID_CRIADO);
            if (criado != null && criado.toString().matches("[0-9]{1,19}")) {
                detalhes += (detalhes.isEmpty() ? "" : ", ") + "idCriado=" + criado;
            }
            String usuario = String.valueOf(request.getAttribute(USUARIO));
            if (!usuario.matches("[0-9]{1,19}")) usuario = "anonimo";
            try {
                jdbc.update("INSERT INTO auditoria_pendente (id, ocorrido_em, usuario, metodo, recurso, detalhes, status_http) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        UUID.randomUUID().toString(), ocorrido.toString(), usuario, limitar(request.getMethod(), 10),
                        recurso, limitar(detalhes, 1000), falhou ? 500 : response.getStatus());
            } catch (RuntimeException e) {
                log.error("Não foi possível registrar o evento de auditoria no banco.", e);
            }
        }
    }

    private String limitar(String valor, int tamanho) { return valor.substring(0, Math.min(valor.length(), tamanho)); }
}
