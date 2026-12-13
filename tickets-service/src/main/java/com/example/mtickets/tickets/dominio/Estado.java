package com.example.mtickets.tickets.dominio;

public enum Estado {
    PENDIENTE("Pendiente"),
    REVISADO("Revisado"),
    ASIGNADO("Asignado"),
    EN_PROCESO("En proceso"),
    SOLUCIONADO("Solucionado"),
    CERRADO("Cerrado"),
    CANCELADO("Cancelado");

    private final String etiqueta;

    Estado(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
