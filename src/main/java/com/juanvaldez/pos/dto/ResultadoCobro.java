package com.juanvaldez.pos.dto;

import com.juanvaldez.pos.model.Cobro;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class ResultadoCobro {

    private final Cobro cobro;
    private final List<String> advertenciasStock;
}
