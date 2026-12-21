package com.villacrespo.back.controller;

import com.villacrespo.back.model.Territorio;
import com.villacrespo.back.repository.TerritorioRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/territorios")
public class TerritorioController {
    private final TerritorioRepository territorioRepository;

    public TerritorioController(TerritorioRepository territorioRepository) {
        this.territorioRepository = territorioRepository;
    }
    @GetMapping("/traer")
    public List<Territorio> traerTerritorios(){
        return territorioRepository.findAll();
    }
}
