package com.helpdeskai.dashboard.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class DashboardResumen {
    private long totalTickets;
    private long ticketsAbiertos;
    private long ticketsResueltos;
    private long ticketsSinAsignar;
    private double tiempoPromedioResolucionHoras;

    private List<ConteoDto> porEstado;
    private List<ConteoDto> porPrioridad;
    private List<ConteoDto> porCategoria;
    private List<ConteoDto> cargaPorTecnico;

    private long iaAceptados;
    private long iaCorregidos;
    private long iaPendientes;
    private double iaPorcentajeEfectividad;
}
