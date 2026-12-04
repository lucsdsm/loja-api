package br.edu.ifrn.loja_api.auditoria;

public record EventoAuditoria(String id, String ocorridoEm, String usuario, String metodo,
                              String recurso, String detalhes, int statusHttp) {}
