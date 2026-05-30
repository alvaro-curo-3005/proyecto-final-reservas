package com.uni.reservas.model;

public class Asiento {

    private String id;
    private String zona;
    private int fila;
    private int numero;
    private double precio;
    private EstadoAsiento estado;

    public enum EstadoAsiento {
        DISPONIBLE,
        RESERVADO,
        VENDIDO
    }

    public Asiento() {}

    public Asiento(String id, String zona, int fila, int numero, double precio) {
        this.id = id;
        this.zona = zona;
        this.fila = fila;
        this.numero = numero;
        this.precio = precio;
        this.estado = EstadoAsiento.DISPONIBLE;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }

    public int getFila() { return fila; }
    public void setFila(int fila) { this.fila = fila; }

    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public EstadoAsiento getEstado() { return estado; }
    public void setEstado(EstadoAsiento estado) { this.estado = estado; }

    @Override
    public String toString() {
        return "Asiento{" + "id='" + id + '\'' + ", zona='" + zona + '\'' +
               ", fila=" + fila + ", numero=" + numero +
               ", precio=" + precio + ", estado=" + estado + '}';
    }
}
