package com.uni.reservas.model;

public class ReservaRequest {

    private String asientoId;
    private String usuarioId;

    public ReservaRequest() {}

    public ReservaRequest(String asientoId, String usuarioId) {
        this.asientoId = asientoId;
        this.usuarioId = usuarioId;
    }

    public String getAsientoId() { return asientoId; }
    public void setAsientoId(String asientoId) { this.asientoId = asientoId; }

    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }

    @Override
    public String toString() {
        return "ReservaRequest{asientoId='" + asientoId + "', usuarioId='" + usuarioId + "'}";
    }
}
