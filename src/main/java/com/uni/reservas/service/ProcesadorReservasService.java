package com.uni.reservas.service;

import com.uni.reservas.model.ReservaRequest;
import com.uni.reservas.model.Ticket;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.*;

/*
 * Patrón Productor-Consumidor:
 *
 * Productor:  ReservaController (HTTP) -> cola BlockingQueue
 * Consumidor: Pool de hilos (ExecutorService) procesan la cola
 *
 * Beneficios:
 * - Desacopla la recepción HTTP del procesamiento pesado
 * - Tolerancia a picos de tráfico (la cola actúa como buffer)
 * - Escalabilidad vertical (más hilos consumidores según demanda)
 */
@Service
public class ProcesadorReservasService {

    private static final Logger log = LoggerFactory.getLogger(ProcesadorReservasService.class);

    private final InventarioService inventarioService;
    private final RabbitTemplate rabbitTemplate;

    // Cola interna que actúa como buffer de peticiones
    private final BlockingQueue<ReservaRequest> colaReservas = new LinkedBlockingQueue<>(2000);

    // Pool de hilos consumidores
    private final ExecutorService executor = Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors(),
            r -> {
                Thread t = new Thread(r, "consumidor-reservas-" + Thread.activeCount());
                t.setDaemon(true);
                return t;
            }
    );

    private volatile boolean activo = true;

    public ProcesadorReservasService(InventarioService inventarioService,
                                     RabbitTemplate rabbitTemplate) {
        this.inventarioService = inventarioService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @PostConstruct
    public void iniciarConsumidores() {
        int numConsumidores = Runtime.getRuntime().availableProcessors();
        log.info("Iniciando {} consumidores de reservas", numConsumidores);
        for (int i = 0; i < numConsumidores; i++) {
            executor.submit(this::loopConsumidor);
        }
    }

    @PreDestroy
    public void detener() {
        activo = false;
        executor.shutdownNow();
        try {
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ========== MÉTODO PRODUCTOR ==========
    // Llamado por el controller REST. NO bloquea al usuario HTTP.
    public boolean encolarSolicitud(ReservaRequest request) {
        boolean ofrecido = colaReservas.offer(request);
        if (!ofrecido) {
            log.warn("Cola llena, rechazando solicitud de usuario {}", request.getUsuarioId());
        }
        return ofrecido;
    }

    // ========== MÉTODO CONSUMIDOR (corre en hilos del pool) ==========
    private void loopConsumidor() {
        while (activo) {
            try {
                // take() bloqua el hilo hasta que haya un elemento disponible
                ReservaRequest request = colaReservas.take();
                procesar(request);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void procesar(ReservaRequest request) {
        log.debug("[{}] Procesando solicitud de {} para asiento {}",
                Thread.currentThread().getName(), request.getUsuarioId(), request.getAsientoId());

        Ticket ticket = inventarioService.reservar(request.getAsientoId(), request.getUsuarioId());

        if (ticket != null) {
            // Reserva exitosa -> publicar mensaje ASÍNCRONO en RabbitMQ
            publicarTicketEmitido(ticket);
        }
    }

    private void publicarTicketEmitido(Ticket ticket) {
        try {
            // Usamos convertAndSend con routing key; RabbitTemplate es thread-safe
            rabbitTemplate.convertAndSend(
                    com.uni.reservas.config.RabbitMQConfig.EXCHANGE_NAME,
                    com.uni.reservas.config.RabbitMQConfig.ROUTING_KEY,
                    ticket
            );
            log.info("[RabbitMQ] Ticket publicado: {}", ticket.getCodigo());
        } catch (Exception e) {
            log.error("Error publicando ticket en RabbitMQ: {}", e.getMessage());
        }
    }

    // Para monitoreo
    public int getColaSize() {
        return colaReservas.size();
    }
}
