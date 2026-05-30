package com.uni.reservas.controller;

import com.uni.reservas.model.Asiento;
import com.uni.reservas.model.ReservaRequest;
import com.uni.reservas.service.InventarioService;
import com.uni.reservas.service.ProcesadorReservasService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReservaController {

    private static final Logger log = LoggerFactory.getLogger(ReservaController.class);

    private final InventarioService inventarioService;
    private final ProcesadorReservasService procesadorService;

    public ReservaController(InventarioService inventarioService,
                             ProcesadorReservasService procesadorService) {
        this.inventarioService = inventarioService;
        this.procesadorService = procesadorService;
    }

    @GetMapping("/asientos")
    public ResponseEntity<List<Asiento>> listarDisponibles() {
        List<Asiento> disponibles = inventarioService.getDisponibles();
        return ResponseEntity.ok(disponibles);
    }

    @PostMapping("/reservas")
    public ResponseEntity<Map<String, String>> crearReserva(@RequestBody ReservaRequest request) {
        log.info("Solicitud recibida: {}", request);

        if (request.getAsientoId() == null || request.getUsuarioId() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "asientoId y usuarioId son requeridos"));
        }

        boolean encolada = procesadorService.encolarSolicitud(request);

        if (encolada) {
            return ResponseEntity.accepted()
                    .body(Map.of("mensaje", "Solicitud recibida. Procesando...",
                            "asientoId", request.getAsientoId(),
                            "usuarioId", request.getUsuarioId()));
        } else {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Sistema saturado. Intente nuevamente."));
        }
    }
}
