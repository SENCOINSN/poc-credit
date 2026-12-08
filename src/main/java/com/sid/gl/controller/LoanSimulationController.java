package com.sid.gl.controller;

import com.sid.gl.LoanApiPath;
import com.sid.gl.dto.LoanSimulationRequest;
import com.sid.gl.dto.LoanSimulationResponse;
import com.sid.gl.service.LoanSimulationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Loan Simulation", description = "Simulation indicative de mensualités, sans authentification")
public class LoanSimulationController {

    private final LoanSimulationService simulationService;

    public LoanSimulationController(LoanSimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @Operation(summary = "Simuler plusieurs durées de crédit", description = "Endpoint public, sans authentification")
    @PostMapping(LoanApiPath.SIMULATE)
    public ResponseEntity<LoanSimulationResponse> simulate(@RequestBody LoanSimulationRequest request) {
        return ResponseEntity.ok(simulationService.simulate(request));
    }
}
