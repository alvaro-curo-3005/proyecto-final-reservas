package com.uni.reservas.model;

import java.time.Instant;

public class Ticket {

    private String codigo;
    private String asientoId;
    private String usuarioId;
    private String zona;
    private int fila;
    private int numero;
    private double precio;
    private Instant emitidoEn;

    public Ticket() {}

    public Ticket(String codigo, String asientoId, String usuarioId,
                  String zona, int fila, int numero, double precio) {
        this.codigo = codigo;
        this.asientoId = asientoId;
        this.usuarioId = usuarioId;
        this.zona = zona;
        this.fila = fila;
        this.numero = numero;
        this.precio = precio;
        this.emitidoEn = Instant.now();
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getAsientoId() { return asientoId; }
    public void setAsientoId(String asientoId) { this.asientoId = asientoId; }

    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }

    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }

    public int getFila() { return fila; }
    public void setFila(int fila) { this.fila = fila; }

    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public Instant getEmitidoEn() { return emitidoEn; }
    public void setEmitidoEn(Instant emitidoEn) { this.emitidoEn = emitidoEn; }

    @Override
    public String toString() {
        return "Ticket{codigo='" + codigo + '\'' + ", asiento='" + asientoId +
               '\'' + ", usuario='" + usuarioId + '\'' + ", emitido=" + emitidoEn + '}';
    }
}
