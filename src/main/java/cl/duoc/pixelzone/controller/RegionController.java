package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.model.Comuna;
import cl.duoc.pixelzone.model.Region;
import cl.duoc.pixelzone.repository.ComunaRepository;
import cl.duoc.pixelzone.repository.RegionRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/regiones")
@Tag(name = "Regiones y comunas")
public class RegionController {

    private final RegionRepository regiones;
    private final ComunaRepository comunas;

    public RegionController(RegionRepository regiones, ComunaRepository comunas) {
        this.regiones = regiones;
        this.comunas = comunas;
    }

    @Operation(summary = "Lista las regiones de Chile")
    @GetMapping
    public List<Region> listar() {
        return regiones.findAll(Sort.by("id"));
    }

    @Operation(summary = "Lista las comunas de una región")
    @GetMapping("/{id}/comunas")
    public List<Comuna> comunas(@PathVariable Long id) {
        return comunas.findByRegionIdOrderByNombre(id);
    }
}
