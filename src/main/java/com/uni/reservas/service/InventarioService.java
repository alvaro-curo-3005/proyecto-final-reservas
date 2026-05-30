package com.uni.reservas.service;

import com.uni.reservas.model.Asiento;
import com.uni.reservas.model.Asiento.EstadoAsiento;
import com.uni.reservas.model.Ticket;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

@Service
public class InventarioService {

    private static final Logger log = LoggerFactory.getLogger(InventarioService.class);

    // Mapa global de asientos: thread-safe para iteraciones
    private final Map<String, Asiento> asientos = new ConcurrentHashMap<>();

    /*
     * Un ReadWriteLock por asiento permite:
     * - MULTIPLES lectores simultáneos (ver disponibilidad sin bloquearse entre sí)
     * - UN SOLO escritor exclusivo (reservar un asiento)
     *
     * Deadlock avoidance:
     * Cada hilo adquiere el lock de UN SOLO asiento a la vez.
     * Al no haber adquisición anidada de múltiples locks, se elimina
     * la condición de "circular wait" necesaria para un deadlock.
     */
    private final Map<String, ReadWriteLock> locksPorAsiento = new ConcurrentHashMap<>();

    @PostConstruct
    public void inicializar() {
        // Simulamos el estadio: 3 zonas, 5 filas, 4 asientos por fila = 60 asientos
        String[] zonas = {"Norte", "Sur", "Oriente"};
        double[] precios = {250.0, 300.0, 180.0};
        int contador = 0;
        for (int z = 0; z < zonas.length; z++) {
            for (int fila = 1; fila <= 5; fila++) {
                for (int num = 1; num <= 4; num++) {
                    contador++;
                    String id = "A" + String.format("%03d", contador);
                    Asiento a = new Asiento(id, zonas[z], fila, num, precios[z]);
                    asientos.put(id, a);
                    locksPorAsiento.put(id, new ReentrantReadWriteLock(true)); // fair = true
                }
            }
        }
        log.info("Inventario inicializado con {} asientos", asientos.size());
    }

    // Solo para pruebas: expone 10 asientos específicos para la prueba de estrés
    @PostConstruct
    public void marcarAsientosDePrueba() {
        // Sin acción adicional; los primeros 10 IDs (A001-A010) son los de alta demanda
    }

    public List<Asiento> getDisponibles() {
        // Lock de LECTURA: múltiples hilos pueden leer simultáneamente
        // Tomamos snapshot bajo locks individuales para consistencia
        return asientos.values().stream()
                .filter(a -> {
                    ReadWriteLock lock = locksPorAsiento.get(a.getId());
                    if (lock == null) return false;
                    lock.readLock().lock();
                    try {
                        return a.getEstado() == EstadoAsiento.DISPONIBLE;
                    } finally {
                        lock.readLock().unlock();
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * Intenta reservar un asiento de forma atómica.
     * @return Ticket si la reserva fue exitosa, null si ya estaba ocupado.
     */
    public Ticket reservar(String asientoId, String usuarioId) {
        ReadWriteLock lock = locksPorAsiento.get(asientoId);
        if (lock == null) {
            log.warn("Asiento {} no existe", asientoId);
            return null;
        }

        // Lock de ESCRITURA: exclusivo para este asiento
        lock.writeLock().lock();
        try {
            Asiento asiento = asientos.get(asientoId);
            if (asiento == null) return null;

            if (asiento.getEstado() != EstadoAsiento.DISPONIBLE) {
                log.warn("Asiento {} ya {} - rechazado para usuario {}",
                        asientoId, asiento.getEstado(), usuarioId);
                return null;
            }

            // Marcar como RESERVADO
            asiento.setEstado(EstadoAsiento.RESERVADO);

            // Generar ticket
            String codigo = "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            Ticket ticket = new Ticket(codigo, asientoId, usuarioId,
                    asiento.getZona(), asiento.getFila(),
                    asiento.getNumero(), asiento.getPrecio());

            log.info("RESERVA EXITOSA | asiento={} | usuario={} | ticket={} | hilo={}",
                    asientoId, usuarioId, codigo, Thread.currentThread().getName());

            return ticket;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public int contarDisponibles() {
        return (int) asientos.values().stream()
                .filter(a -> a.getEstado() == EstadoAsiento.DISPONIBLE)
                .count();
    }

    public Asiento getAsiento(String id) {
        ReadWriteLock lock = locksPorAsiento.get(id);
        if (lock == null) return null;
        lock.readLock().lock();
        try {
            Asiento a = asientos.get(id);
            return a != null ? new Asiento(a.getId(), a.getZona(), a.getFila(),
                    a.getNumero(), a.getPrecio()) : null;
        } finally {
            lock.readLock().unlock();
        }
    }
}
