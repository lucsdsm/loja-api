package br.edu.ifrn.auditoria;

public record EventoAuditoria(String id, String ocorridoEm, String usuario, String metodo,
                              String recurso, String detalhes, int statusHttp) {}
