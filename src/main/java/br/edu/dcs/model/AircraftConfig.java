package br.edu.dcs.model;

import java.util.List;

/**
 * Configuração física de um tipo de aeronave.
 * Define layout de colunas, fileiras totais e fileiras de saída de emergência.
 * O mapa de assentos é gerado a partir desta configuração + AirlineBusinessRules.
 */
public class AircraftConfig {

    private final String iataType;       // código IATA, ex: "320", "73H", "E95"
    private final String displayName;    // ex: "Airbus A320-200"
    private final int[] columnLayout;    // assentos por grupo, ex: [3,3] narrowbody, [2,2] E-Jet
    private final int physicalRows;      // total de fileiras físicas
    private final List<Integer> exitRows;
    private final int physicalCapacity;  // capacidade física máxima

    public AircraftConfig(String iataType, String displayName, int[] columnLayout,
                          int physicalRows, List<Integer> exitRows) {
        this.iataType = iataType;
        this.displayName = displayName;
        this.columnLayout = columnLayout;
        this.physicalRows = physicalRows;
        this.exitRows = exitRows;
        int sum = 0;
        for (int c : columnLayout) sum += c;
        this.physicalCapacity = physicalRows * sum;
    }

    public String getIataType()        { return iataType; }
    public String getDisplayName()     { return displayName; }
    public int[]  getColumnLayout()    { return columnLayout; }
    public int    getPhysicalRows()    { return physicalRows; }
    public List<Integer> getExitRows() { return exitRows; }
    public int    getPhysicalCapacity(){ return physicalCapacity; }

    public boolean isExitRow(int row)  { return exitRows.contains(row); }

    public int totalColumnsPerRow() {
        int sum = 0;
        for (int c : columnLayout) sum += c;
        return sum;
    }

    /** Etiquetas de coluna (ex: A,B,C,D,E,F para 3-3; A,B,C,D para 2-2). */
    public String[] columnLabels() {
        String[] all = {"A","B","C","D","E","F","G","H","J","K"};
        String[] labels = new String[totalColumnsPerRow()];
        for (int i = 0; i < labels.length; i++) labels[i] = all[i];
        return labels;
    }
}
