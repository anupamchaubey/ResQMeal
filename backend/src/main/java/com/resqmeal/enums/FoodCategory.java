package com.resqmeal.enums;

import lombok.Getter;

@Getter
public enum FoodCategory {
    COOKED_MEALS(55000.0, 2.8, 12.0, 3.5),
    DAIRY(65000.0, 3.2, 24.0, 4.0),
    MEAT_POULTRY(68000.0, 4.5, 16.0, 5.0),
    BAKERY(45000.0, 1.4, 36.0, 1.8),
    PRODUCE(48000.0, 1.2, 48.0, 1.5);

    /** Category-specific Arrhenius activation energy (J/mol). */
    private final double activationEnergyJPerMol;
    /** Landfill GHG emission factor gamma_cat (kg CO2e / kg food). */
    private final double landfillEmissionFactor;
    /** Nominal baseline shelf-life (hours) at 4°C. */
    private final double baselineShelfLifeHours;
    /** Estimated charitable valuation ($/kg) for tax receipts. */
    private final double estimatedValuePerKgUsd;

    FoodCategory(double activationEnergyJPerMol, double landfillEmissionFactor,
                 double baselineShelfLifeHours, double estimatedValuePerKgUsd) {
        this.activationEnergyJPerMol = activationEnergyJPerMol;
        this.landfillEmissionFactor = landfillEmissionFactor;
        this.baselineShelfLifeHours = baselineShelfLifeHours;
        this.estimatedValuePerKgUsd = estimatedValuePerKgUsd;
    }
}
